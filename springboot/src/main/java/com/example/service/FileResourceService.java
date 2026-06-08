package com.example.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.example.dao.FileAccessLogDao;
import com.example.dao.FileResourceDao;
import com.example.dao.FileResourcePermissionDao;
import com.example.dao.FileShareLinkDao;
import com.example.entity.FileAccessLog;
import com.example.entity.FileResource;
import com.example.entity.FileResourcePermission;
import com.example.entity.FileShareLink;
import com.example.entity.User;
import com.example.exception.CustomException;
import com.example.common.JwtTokenUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileResourceService {

    private static final String ROOT_PATH = System.getProperty("user.home") + "/springboot_files/rbac/";

    @Resource
    private FileResourceDao fileResourceDao;
    @Resource
    private FileAccessLogDao fileAccessLogDao;
    @Resource
    private FileResourcePermissionDao fileResourcePermissionDao;
    @Resource
    private FileShareLinkDao fileShareLinkDao;
    @Resource
    private RbacService rbacService;
    @Resource
    private AuditChainService auditChainService;

    public List<FileResource> findChildren(Integer parentId) {
        return fileResourceDao.findChildren(parentId);
    }

    public List<FileResource> findAccessibleChildren(Integer parentId, User user, HttpServletRequest request) {
        if (parentId != null) {
            assertResourcePermission(parentId, user, RbacService.FILE_READ, request);
        }
        List<FileResource> all = findChildren(parentId);
        List<FileResource> visible = new ArrayList<>();
        for (FileResource resource : all) {
            if (canAccess(resource, user, RbacService.FILE_READ)) {
                visible.add(resource);
            }
        }
        return visible;
    }

    public FileResource findById(Integer id) {
        if (id == null) return null;
        return fileResourceDao.findActiveById(id);
    }

    public FileResource createFolder(String name, Integer parentId, User user, HttpServletRequest request) {
        validateName(name);
        if (parentId != null) {
            assertFolder(parentId);
            assertResourcePermission(parentId, user, RbacService.FILE_CREATE, request);
        }
        FileResource folder = new FileResource();
        folder.setName(name.trim());
        folder.setOriginalName(name.trim());
        folder.setType("FOLDER");
        folder.setParentId(parentId);
        folder.setSize(0L);
        folder.setOwnerId(user == null ? null : user.getId());
        folder.setVisibility("PRIVATE");
        folder.setDeleted(false);
        folder.setCreatedAt(DateUtil.now());
        folder.setUpdatedAt(DateUtil.now());
        fileResourceDao.insertSelective(folder);
        log(user, folder, "FILE_CREATE", true, "新建文件夹", request);
        return folder;
    }

    public FileResource upload(MultipartFile file, Integer parentId, User user, HttpServletRequest request) {
        if (file == null || file.isEmpty()) throw new CustomException("请选择文件");
        if (parentId != null) {
            assertFolder(parentId);
            assertResourcePermission(parentId, user, RbacService.FILE_UPLOAD, request);
        }
        String originalName = file.getOriginalFilename();
        if (StrUtil.isBlank(originalName)) originalName = "unnamed";
        String safeName = sanitizeName(originalName);
        String storageName = System.currentTimeMillis() + "-" + UUID.randomUUID() + "-" + safeName;
        File dir = new File(ROOT_PATH);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new CustomException("创建文件存储目录失败");
        }
        File target = new File(dir, storageName);
        try {
            file.transferTo(target);
        } catch (Exception e) {
            throw new CustomException("文件上传失败：" + e.getMessage());
        }

        FileResource resource = new FileResource();
        resource.setName(safeName);
        resource.setOriginalName(originalName);
        resource.setType("FILE");
        resource.setParentId(parentId);
        resource.setStorageName(storageName);
        resource.setStoragePath(target.getAbsolutePath());
        resource.setContentType(file.getContentType());
        resource.setSize(file.getSize());
        resource.setOwnerId(user == null ? null : user.getId());
        resource.setVisibility("PRIVATE");
        resource.setDeleted(false);
        resource.setCreatedAt(DateUtil.now());
        resource.setUpdatedAt(DateUtil.now());
        fileResourceDao.insertSelective(resource);
        log(user, resource, "FILE_UPLOAD", true, "上传文件", request);
        return resource;
    }

    public FileResource update(Integer id, String name, Integer parentId, User user, HttpServletRequest request) {
        FileResource old = mustFind(id);
        assertResourcePermission(id, user, RbacService.FILE_UPDATE, request);
        if (parentId != null) assertFolder(parentId);
        if (StrUtil.isNotBlank(name)) {
            old.setName(sanitizeName(name));
        }
        old.setParentId(parentId);
        old.setUpdatedAt(DateUtil.now());
        fileResourceDao.updateByPrimaryKeySelective(old);
        log(user, old, "FILE_UPDATE", true, "更新资源信息", request);
        return old;
    }

    public void delete(Integer id, User user, HttpServletRequest request) {
        FileResource resource = mustFind(id);
        assertResourcePermission(id, user, RbacService.FILE_DELETE, request);
        markDeletedRecursively(resource);
        log(user, resource, "FILE_DELETE", true, "删除资源，进入回收站", request);
    }

    public List<FileResource> findTrash() {
        return fileResourceDao.findTrash();
    }

    public void restore(Integer id, User user, HttpServletRequest request) {
        FileResource resource = mustFindAny(id);
        if (!Boolean.TRUE.equals(resource.getDeleted())) {
            throw new CustomException("资源不在回收站中");
        }
        FileResource parent = resource.getParentId() == null ? null : fileResourceDao.findAnyById(resource.getParentId());
        if (parent != null && Boolean.TRUE.equals(parent.getDeleted())) {
            resource.setParentId(null);
        }
        restoreRecursively(resource);
        log(user, resource, "FILE_RESTORE", true, "从回收站恢复资源", request);
    }

    public void purge(Integer id, User user, HttpServletRequest request) {
        FileResource resource = mustFindAny(id);
        if (!Boolean.TRUE.equals(resource.getDeleted())) {
            throw new CustomException("资源不在回收站中");
        }
        purgeRecursively(resource);
        log(user, resource, "FILE_PURGE", true, "彻底删除资源", request);
    }

    public FileShareLink createShare(Integer resourceId, Map<String, Object> params, User user, HttpServletRequest request) {
        FileResource resource = mustFind(resourceId);
        if (!"FILE".equals(resource.getType())) {
            throw new CustomException("只有文件可以生成分享链接");
        }
        assertResourcePermission(resourceId, user, RbacService.FILE_DOWNLOAD, request);

        FileShareLink link = new FileShareLink();
        link.setResourceId(resourceId);
        link.setToken(UUID.randomUUID().toString().replace("-", ""));
        link.setAccessCode(blankToNull(stringParam(params, "accessCode")));
        link.setExpireAt(blankToNull(stringParam(params, "expireAt")));
        link.setMaxDownloads(normalizeMaxDownloads(integerParam(params, "maxDownloads")));
        link.setDownloadCount(0);
        link.setAllowAnonymous(booleanParam(params, "allowAnonymous", true));
        link.setEnabled(true);
        link.setCreatedBy(user == null ? null : user.getId());
        link.setCreatedAt(DateUtil.now());
        validateExpireAt(link.getExpireAt());
        fileShareLinkDao.insertSelective(link);
        log(user, resource, "SHARE_CREATE", true, "创建文件分享链接", request);
        return fileShareLinkDao.findByToken(link.getToken());
    }

    public List<FileShareLink> findShares(Integer resourceId, User user, HttpServletRequest request) {
        mustFind(resourceId);
        assertResourcePermission(resourceId, user, RbacService.FILE_DOWNLOAD, request);
        return fileShareLinkDao.findByResourceId(resourceId);
    }

    public void disableShare(Integer shareId, User user, HttpServletRequest request) {
        FileShareLink link = fileShareLinkDao.selectByPrimaryKey(shareId);
        if (link == null) throw new CustomException("分享链接不存在");
        FileResource resource = mustFind(link.getResourceId());
        assertResourcePermission(resource.getId(), user, RbacService.FILE_UPDATE, request);
        fileShareLinkDao.disableById(shareId);
        log(user, resource, "SHARE_DISABLE", true, "停用文件分享链接", request);
    }

    public Map<String, Object> shareInfo(String token) {
        FileShareLink link = mustFindShare(token);
        FileResource resource = fileResourceDao.findAnyById(link.getResourceId());
        boolean resourceAvailable = resource != null && !Boolean.TRUE.equals(resource.getDeleted());
        boolean expired = isExpired(link);
        boolean exceeded = isDownloadLimitExceeded(link);
        Map<String, Object> map = new HashMap<>();
        map.put("token", link.getToken());
        map.put("resourceName", resource == null ? link.getResourceName() : resource.getName());
        map.put("expireAt", link.getExpireAt());
        map.put("maxDownloads", link.getMaxDownloads());
        map.put("downloadCount", link.getDownloadCount());
        map.put("allowAnonymous", link.getAllowAnonymous());
        map.put("needAccessCode", StrUtil.isNotBlank(link.getAccessCode()));
        map.put("enabled", link.getEnabled());
        map.put("expired", expired);
        map.put("downloadLimitExceeded", exceeded);
        map.put("available", Boolean.TRUE.equals(link.getEnabled()) && resourceAvailable && !expired && !exceeded);
        return map;
    }

    public ShareDownload resolveShareDownload(String token, String accessCode, HttpServletRequest request) {
        FileShareLink link = mustFindShare(token);
        FileResource resource = fileResourceDao.findAnyById(link.getResourceId());
        User user = null;
        try {
            if (resource == null || Boolean.TRUE.equals(resource.getDeleted())) {
                throw new CustomException("分享的文件已不存在");
            }
            if (!Boolean.TRUE.equals(link.getEnabled())) {
                throw new CustomException("分享链接已停用");
            }
            if (isExpired(link)) {
                throw new CustomException("分享链接已过期");
            }
            if (isDownloadLimitExceeded(link)) {
                throw new CustomException("分享链接已达到最大下载次数");
            }
            if (StrUtil.isNotBlank(link.getAccessCode()) && !link.getAccessCode().equals(accessCode)) {
                throw new CustomException("提取码错误");
            }
            if (!Boolean.TRUE.equals(link.getAllowAnonymous())) {
                user = JwtTokenUtils.getCurrentUser();
                if (user == null) {
                    throw new CustomException("该分享需要登录后访问");
                }
                if (!canAccess(resource, user, RbacService.FILE_DOWNLOAD)) {
                    throw new CustomException("当前用户没有该文件的下载权限");
                }
            }
            File file = fileOnDisk(resource);
            fileShareLinkDao.incrementDownloadCount(link.getId());
            log(user, resource, "SHARE_DOWNLOAD", true, "通过分享链接下载", request);
            return new ShareDownload(resource, file);
        } catch (CustomException e) {
            log(user, resource, "SHARE_DOWNLOAD", false, e.getMessage(), request);
            throw e;
        }
    }

    public File fileOnDisk(FileResource resource) {
        if (resource == null || !"FILE".equals(resource.getType())) throw new CustomException("文件不存在");
        File file = new File(resource.getStoragePath());
        if (!file.exists()) throw new CustomException("磁盘文件不存在");
        return file;
    }

    public String detectContentType(File file, FileResource resource) {
        if (resource != null && StrUtil.isNotBlank(resource.getContentType())) return resource.getContentType();
        try {
            String type = Files.probeContentType(file.toPath());
            return type == null ? "application/octet-stream" : type;
        } catch (Exception e) {
            return "application/octet-stream";
        }
    }

    public List<FileAccessLog> findAccessLogs() {
        return fileAccessLogDao.findAllOrdered();
    }

    public List<FileResourcePermission> findAcl(Integer resourceId) {
        mustFind(resourceId);
        return fileResourcePermissionDao.findByResourceId(resourceId);
    }

    public void saveAcl(Integer resourceId, List<Map<String, Integer>> items, User user, HttpServletRequest request) {
        FileResource resource = mustFind(resourceId);
        if (!rbacService.isSuperAdmin(user) && !rbacService.hasPermission(user, RbacService.PERMISSION_MANAGE)) {
            throw new CustomException("权限不足，缺少权限：" + RbacService.PERMISSION_MANAGE);
        }
        fileResourcePermissionDao.deleteByResourceId(resourceId);
        if (items != null) {
            for (Map<String, Integer> item : items) {
                if (item == null || item.get("roleId") == null || item.get("permissionId") == null) continue;
                FileResourcePermission permission = new FileResourcePermission();
                permission.setResourceId(resourceId);
                permission.setRoleId(item.get("roleId"));
                permission.setPermissionId(item.get("permissionId"));
                permission.setCreatedAt(DateUtil.now());
                fileResourcePermissionDao.insertSelective(permission);
            }
        }
        log(user, resource, "RESOURCE_PERMISSION_UPDATE", true, "更新文件级权限", request);
    }

    public void assertResourcePermission(Integer resourceId, User user, String permissionCode, HttpServletRequest request) {
        FileResource resource = mustFind(resourceId);
        boolean allowed = canAccess(resource, user, permissionCode);
        if (!allowed) {
            log(user, resource, permissionCode, false, "文件级权限拒绝", request);
            throw new CustomException("文件级权限不足：" + permissionCode);
        }
    }

    public boolean canAccess(FileResource resource, User user, String permissionCode) {
        if (resource == null || user == null || permissionCode == null) return false;
        if (rbacService.isSuperAdmin(user)) return true;
        if (resource.getOwnerId() != null && resource.getOwnerId().equals(user.getId())) return true;

        Integer nearestAclResourceId = findNearestAclResourceId(resource);
        if (nearestAclResourceId == null) {
            return rbacService.hasPermission(user, permissionCode);
        }

        List<Integer> roleIds = rbacService.findRoleIdsForUser(user);
        if (roleIds == null || roleIds.isEmpty()) return false;
        Set<Integer> userRoleSet = new HashSet<>(roleIds);
        List<FileResourcePermission> acl = fileResourcePermissionDao.findByResourceId(nearestAclResourceId);
        for (FileResourcePermission item : acl) {
            if (item.getRoleId() != null
                    && userRoleSet.contains(item.getRoleId())
                    && permissionCode.equals(item.getPermissionCode())) {
                return true;
            }
        }
        return false;
    }

    public void log(User user, FileResource resource, String action, boolean allowed, String reason, HttpServletRequest request) {
        try {
            FileAccessLog log = new FileAccessLog();
            log.setUserId(user == null ? null : user.getId());
            log.setUsername(user == null ? "anonymous" : user.getName());
            log.setResourceId(resource == null ? null : resource.getId());
            log.setResourceName(resource == null ? null : resource.getName());
            log.setAction(action);
            log.setAllowed(allowed);
            log.setReason(reason);
            log.setIp(request == null ? null : request.getRemoteAddr());
            log.setTime(DateUtil.now());
            fileAccessLogDao.insertSelective(log);

            // 审计哈希链：先写入拿到自增ID，再根据上一条日志计算 current_hash 和 signature
            FileAccessLog previous = auditChainService.findPreviousLog(log.getId());
            String hash = auditChainService.computeHash(previous, log);
            String signature = auditChainService.computeSignature(hash);
            log.setHash(hash);
            log.setPreviousHash(previous != null ? previous.getHash() : null);
            log.setSignature(signature);
            fileAccessLogDao.updateByPrimaryKeySelective(log);
        } catch (Exception e) {
            // 审计日志不能影响主流程。
        }
    }

    private void markDeletedRecursively(FileResource resource) {
        List<FileResource> children = fileResourceDao.findChildrenAny(resource.getId());
        for (FileResource child : children) {
            markDeletedRecursively(child);
        }
        resource.setDeleted(true);
        resource.setUpdatedAt(DateUtil.now());
        fileResourceDao.updateByPrimaryKeySelective(resource);
    }

    private void restoreRecursively(FileResource resource) {
        resource.setDeleted(false);
        resource.setUpdatedAt(DateUtil.now());
        fileResourceDao.updateByPrimaryKeySelective(resource);
        List<FileResource> children = fileResourceDao.findChildrenAny(resource.getId());
        for (FileResource child : children) {
            if (Boolean.TRUE.equals(child.getDeleted())) {
                restoreRecursively(child);
            }
        }
    }

    private void purgeRecursively(FileResource resource) {
        List<FileResource> children = fileResourceDao.findChildrenAny(resource.getId());
        for (FileResource child : children) {
            purgeRecursively(child);
        }
        if ("FILE".equals(resource.getType()) && StrUtil.isNotBlank(resource.getStoragePath())) {
            File diskFile = new File(resource.getStoragePath());
            if (diskFile.exists() && diskFile.isFile()) {
                diskFile.delete();
            }
        }
        fileShareLinkDao.deleteByResourceId(resource.getId());
        fileResourcePermissionDao.deleteByResourceId(resource.getId());
        fileResourceDao.deleteByPrimaryKey(resource.getId());
    }

    private FileResource mustFind(Integer id) {
        FileResource resource = findById(id);
        if (resource == null) throw new CustomException("资源不存在");
        return resource;
    }

    private FileResource mustFindAny(Integer id) {
        FileResource resource = id == null ? null : fileResourceDao.findAnyById(id);
        if (resource == null) throw new CustomException("资源不存在");
        return resource;
    }

    private FileShareLink mustFindShare(String token) {
        if (StrUtil.isBlank(token)) throw new CustomException("分享链接不存在");
        FileShareLink link = fileShareLinkDao.findByToken(token);
        if (link == null) throw new CustomException("分享链接不存在");
        return link;
    }

    private boolean isExpired(FileShareLink link) {
        if (link == null || StrUtil.isBlank(link.getExpireAt())) return false;
        return DateUtil.parse(link.getExpireAt()).before(new Date());
    }

    private boolean isDownloadLimitExceeded(FileShareLink link) {
        if (link == null || link.getMaxDownloads() == null || link.getMaxDownloads() <= 0) return false;
        int current = link.getDownloadCount() == null ? 0 : link.getDownloadCount();
        return current >= link.getMaxDownloads();
    }

    private void validateExpireAt(String expireAt) {
        if (StrUtil.isBlank(expireAt)) return;
        try {
            DateUtil.parse(expireAt);
        } catch (Exception e) {
            throw new CustomException("过期时间格式不正确");
        }
    }

    private String stringParam(Map<String, Object> params, String key) {
        if (params == null || params.get(key) == null) return null;
        return String.valueOf(params.get(key));
    }

    private Integer integerParam(Map<String, Object> params, String key) {
        if (params == null || params.get(key) == null || "".equals(String.valueOf(params.get(key)))) return null;
        Object value = params.get(key);
        if (value instanceof Number) return ((Number) value).intValue();
        return Integer.valueOf(String.valueOf(value));
    }

    private Boolean booleanParam(Map<String, Object> params, String key, boolean defaultValue) {
        if (params == null || params.get(key) == null || "".equals(String.valueOf(params.get(key)))) return defaultValue;
        Object value = params.get(key);
        if (value instanceof Boolean) return (Boolean) value;
        return Boolean.valueOf(String.valueOf(value));
    }

    private Integer normalizeMaxDownloads(Integer maxDownloads) {
        return maxDownloads == null || maxDownloads < 0 ? 0 : maxDownloads;
    }

    private String blankToNull(String value) {
        return StrUtil.isBlank(value) ? null : value.trim();
    }

    public static class ShareDownload {
        private final FileResource resource;
        private final File file;

        public ShareDownload(FileResource resource, File file) {
            this.resource = resource;
            this.file = file;
        }

        public FileResource getResource() {
            return resource;
        }

        public File getFile() {
            return file;
        }
    }

    private Integer findNearestAclResourceId(FileResource resource) {
        FileResource current = resource;
        while (current != null) {
            Integer count = fileResourcePermissionDao.countByResourceId(current.getId());
            if (count != null && count > 0) {
                return current.getId();
            }
            Integer parentId = current.getParentId();
            current = parentId == null ? null : findById(parentId);
        }
        return null;
    }

    private void assertFolder(Integer id) {
        FileResource parent = mustFind(id);
        if (!"FOLDER".equals(parent.getType())) {
            throw new CustomException("父级资源不是文件夹");
        }
    }

    private void validateName(String name) {
        if (StrUtil.isBlank(name)) throw new CustomException("名称不能为空");
    }

    private String sanitizeName(String name) {
        String safe = name == null ? "unnamed" : name.trim();
        safe = safe.replaceAll("[\\\\/:*?\"<>|]", "_");
        return safe.isEmpty() ? "unnamed" : safe;
    }
}
