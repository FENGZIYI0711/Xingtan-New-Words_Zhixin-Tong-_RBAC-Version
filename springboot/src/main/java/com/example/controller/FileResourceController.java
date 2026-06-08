package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.example.common.RequirePermission;
import com.example.common.Result;
import com.example.entity.FileResource;
import com.example.entity.User;
import com.example.service.FileResourceService;
import com.example.service.RbacService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;

@CrossOrigin
@RestController
@RequestMapping("/fileResource")
public class FileResourceController {

    @Resource
    private FileResourceService fileResourceService;

    @GetMapping("/children")
    @RequirePermission(RbacService.FILE_READ)
    public Result children(@RequestParam(required = false) Integer parentId, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        return Result.success(fileResourceService.findAccessibleChildren(parentId, user, request));
    }

    @PostMapping("/folder")
    @RequirePermission(RbacService.FILE_CREATE)
    public Result createFolder(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        String name = stringValue(params.get("name"));
        Integer parentId = integerValue(params.get("parentId"));
        return Result.success(fileResourceService.createFolder(name, parentId, user, request));
    }

    @PostMapping("/upload")
    @RequirePermission(RbacService.FILE_UPLOAD)
    public Result upload(@RequestParam("file") MultipartFile file,
                         @RequestParam(required = false) Integer parentId,
                         HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        return Result.success(fileResourceService.upload(file, parentId, user, request));
    }

    @PutMapping("/{id}")
    @RequirePermission(RbacService.FILE_UPDATE)
    public Result update(@PathVariable Integer id, @RequestBody Map<String, Object> params, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        String name = stringValue(params.get("name"));
        Integer parentId = integerValue(params.get("parentId"));
        return Result.success(fileResourceService.update(id, name, parentId, user, request));
    }

    @DeleteMapping("/{id}")
    @RequirePermission(RbacService.FILE_DELETE)
    public Result delete(@PathVariable Integer id, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        fileResourceService.delete(id, user, request);
        return Result.success();
    }

    @GetMapping("/trash")
    @RequirePermission(RbacService.AUDIT_VIEW)
    public Result trash() {
        return Result.success(fileResourceService.findTrash());
    }

    @PostMapping("/trash/{id}/restore")
    @RequirePermission(RbacService.FILE_DELETE)
    public Result restore(@PathVariable Integer id, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        fileResourceService.restore(id, user, request);
        return Result.success();
    }

    @DeleteMapping("/trash/{id}/purge")
    @RequirePermission(RbacService.FILE_DELETE)
    public Result purge(@PathVariable Integer id, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        fileResourceService.purge(id, user, request);
        return Result.success();
    }

    @PostMapping("/{id}/share")
    @RequirePermission(RbacService.FILE_DOWNLOAD)
    public Result createShare(@PathVariable Integer id, @RequestBody Map<String, Object> params, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        com.example.entity.FileShareLink link = fileResourceService.createShare(id, params, user, request);
        Map<String, Object> data = new HashMap<>();
        data.put("share", link);
        data.put("downloadUrl", backendBaseUrl(request) + "/share/" + link.getToken() + "/download");
        data.put("sharePath", "/share/" + link.getToken());
        return Result.success(data);
    }

    @GetMapping("/{id}/shares")
    @RequirePermission(RbacService.FILE_DOWNLOAD)
    public Result shares(@PathVariable Integer id, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        return Result.success(fileResourceService.findShares(id, user, request));
    }

    @DeleteMapping("/share/{shareId}")
    @RequirePermission(RbacService.FILE_UPDATE)
    public Result disableShare(@PathVariable Integer shareId, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        fileResourceService.disableShare(shareId, user, request);
        return Result.success();
    }

    @GetMapping("/{id}/download")
    @RequirePermission(RbacService.FILE_DOWNLOAD)
    public void download(@PathVariable Integer id, HttpServletRequest request, HttpServletResponse response) {
        User user = JwtTokenUtils.getCurrentUser();
        FileResource resource = fileResourceService.findById(id);
        fileResourceService.assertResourcePermission(id, user, RbacService.FILE_DOWNLOAD, request);
        File file = fileResourceService.fileOnDisk(resource);
        fileResourceService.log(user, resource, RbacService.FILE_DOWNLOAD, true, "下载文件", request);
        writeFile(response, resource, file, true);
    }

    @GetMapping("/{id}/preview")
    @RequirePermission(RbacService.FILE_READ)
    public void preview(@PathVariable Integer id, HttpServletRequest request, HttpServletResponse response) {
        User user = JwtTokenUtils.getCurrentUser();
        FileResource resource = fileResourceService.findById(id);
        fileResourceService.assertResourcePermission(id, user, RbacService.FILE_READ, request);
        File file = fileResourceService.fileOnDisk(resource);
        fileResourceService.log(user, resource, RbacService.FILE_READ, true, "预览文件", request);
        writeFile(response, resource, file, false);
    }

    @GetMapping("/audit")
    @RequirePermission(RbacService.AUDIT_VIEW)
    public Result audit(@RequestParam(defaultValue = "1") Integer pageNum,
                        @RequestParam(defaultValue = "10") Integer pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return Result.success(PageInfo.of(fileResourceService.findAccessLogs()));
    }

    @GetMapping("/{id}/acl")
    @RequirePermission(RbacService.FILE_READ)
    public Result acl(@PathVariable Integer id) {
        return Result.success(fileResourceService.findAcl(id));
    }

    @PutMapping("/{id}/acl")
    @RequirePermission(RbacService.PERMISSION_MANAGE)
    public Result saveAcl(@PathVariable Integer id, @RequestBody java.util.List<java.util.Map<String, Integer>> items, HttpServletRequest request) {
        User user = JwtTokenUtils.getCurrentUser();
        fileResourceService.saveAcl(id, items, user, request);
        return Result.success();
    }

    private void writeFile(HttpServletResponse response, FileResource resource, File file, boolean attachment) {
        try {
            String contentType = fileResourceService.detectContentType(file, resource);
            response.setContentType(contentType);
            if (attachment) {
                response.addHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(resource.getName(), "UTF-8"));
            }
            try (OutputStream os = response.getOutputStream()) {
                os.write(java.nio.file.Files.readAllBytes(file.toPath()));
                os.flush();
            }
        } catch (Exception e) {
            throw new com.example.exception.CustomException("文件读取失败：" + e.getMessage());
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Integer integerValue(Object value) {
        if (value == null || "".equals(String.valueOf(value))) return null;
        if (value instanceof Number) return ((Number) value).intValue();
        return Integer.valueOf(String.valueOf(value));
    }

    private String backendBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + host + (defaultPort ? "" : ":" + port);
    }
}
