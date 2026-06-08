package com.example.service;

import cn.hutool.core.date.DateUtil;
import com.example.dao.RbacPermissionDao;
import com.example.dao.RbacRoleDao;
import com.example.dao.RbacRolePermissionDao;
import com.example.dao.RbacUserRoleDao;
import com.example.entity.RbacPermission;
import com.example.entity.RbacRole;
import com.example.entity.RbacRolePermission;
import com.example.entity.RbacUserRole;
import com.example.entity.User;
import com.example.exception.CustomException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RbacService {

    private static final Logger log = LoggerFactory.getLogger(RbacService.class);

    public static final String FILE_READ = "FILE_READ";
    public static final String FILE_DOWNLOAD = "FILE_DOWNLOAD";
    public static final String FILE_UPLOAD = "FILE_UPLOAD";
    public static final String FILE_CREATE = "FILE_CREATE";
    public static final String FILE_UPDATE = "FILE_UPDATE";
    public static final String FILE_DELETE = "FILE_DELETE";
    public static final String ROLE_MANAGE = "ROLE_MANAGE";
    public static final String PERMISSION_MANAGE = "PERMISSION_MANAGE";
    public static final String AUDIT_VIEW = "AUDIT_VIEW";

    private static final Set<String> ALL_PERMISSIONS = new HashSet<>(Arrays.asList(
            FILE_READ, FILE_DOWNLOAD, FILE_UPLOAD, FILE_CREATE, FILE_UPDATE, FILE_DELETE,
            ROLE_MANAGE, PERMISSION_MANAGE, AUDIT_VIEW
    ));

    @Resource
    private RbacRoleDao rbacRoleDao;
    @Resource
    private RbacPermissionDao rbacPermissionDao;
    @Resource
    private RbacUserRoleDao rbacUserRoleDao;
    @Resource
    private RbacRolePermissionDao rbacRolePermissionDao;

    public List<RbacRole> findRoles() {
        return rbacRoleDao.findAllOrdered();
    }

    public List<RbacPermission> findPermissions() {
        return rbacPermissionDao.findAllOrdered();
    }

    public List<RbacRole> findRolesByUserId(Integer userId) {
        if (userId == null) return new ArrayList<>();
        return rbacRoleDao.findByUserId(userId);
    }

    public List<RbacPermission> findPermissionsByUserId(Integer userId) {
        if (userId == null) return new ArrayList<>();
        return rbacPermissionDao.findByUserId(userId);
    }

    public List<Integer> findRoleIdsByUserId(Integer userId) {
        if (userId == null) return new ArrayList<>();
        return rbacUserRoleDao.findRoleIdsByUserId(userId);
    }

    public List<Integer> findRoleIdsForUser(User user) {
        List<Integer> roleIds = new ArrayList<>();
        if (user == null) return roleIds;
        try {
            roleIds = findRoleIdsByUserId(user.getId());
        } catch (Exception e) {
            log.warn("读取用户角色失败，将使用旧 role 字段兜底: {}", e.getMessage());
        }
        if (roleIds != null && !roleIds.isEmpty()) {
            return roleIds;
        }
        RbacRole legacyRole = findLegacyMappedRole(user.getRole());
        if (legacyRole != null && legacyRole.getId() != null) {
            roleIds = new ArrayList<>();
            roleIds.add(legacyRole.getId());
        }
        return roleIds == null ? new ArrayList<>() : roleIds;
    }

    public boolean isSuperAdmin(User user) {
        if (user == null) return false;
        if ("ADMIN".equalsIgnoreCase(user.getRole()) || "SUPER_ADMIN".equalsIgnoreCase(user.getRole())) {
            return true;
        }
        try {
            List<RbacRole> roles = findRolesByUserId(user.getId());
            for (RbacRole role : roles) {
                if ("SUPER_ADMIN".equalsIgnoreCase(role.getCode())) {
                    return true;
                }
            }
        } catch (Exception e) {
            log.warn("判断超级管理员失败: {}", e.getMessage());
        }
        return false;
    }

    public List<Integer> findPermissionIdsByRoleId(Integer roleId) {
        if (roleId == null) return new ArrayList<>();
        return rbacRolePermissionDao.findPermissionIdsByRoleId(roleId);
    }

    public Integer findPermissionIdByCode(String code) {
        RbacPermission permission = rbacPermissionDao.findByCode(code);
        return permission == null ? null : permission.getId();
    }

    public Map<String, Object> currentAccess(User user) {
        Map<String, Object> map = new HashMap<>();
        List<RbacRole> roles = new ArrayList<>();
        List<RbacPermission> permissions = new ArrayList<>();
        if (user != null) {
            try {
                roles = findRolesByUserId(user.getId());
                permissions = findPermissionsByUserId(user.getId());
            } catch (Exception e) {
                log.warn("读取 RBAC 表失败，将使用旧 role 字段兜底: {}", e.getMessage());
            }
            if (permissions.isEmpty()) {
                for (String code : legacyPermissions(user.getRole())) {
                    RbacPermission p = new RbacPermission();
                    p.setCode(code);
                    p.setName(code);
                    permissions.add(p);
                }
            }
            if (roles.isEmpty() && user.getRole() != null) {
                RbacRole role = new RbacRole();
                role.setCode(user.getRole());
                role.setName(user.getRole());
                role.setEnabled(true);
                roles.add(role);
            }
        }
        map.put("roles", roles);
        map.put("permissions", permissions);
        return map;
    }

    public boolean hasPermission(User user, String permissionCode) {
        if (user == null || permissionCode == null) return false;
        if (legacyPermissions(user.getRole()).contains(permissionCode)) {
            return true;
        }
        try {
            List<RbacPermission> permissions = findPermissionsByUserId(user.getId());
            for (RbacPermission permission : permissions) {
                if (permissionCode.equals(permission.getCode())) {
                    return true;
                }
            }
        } catch (Exception e) {
            log.warn("RBAC 权限查询失败，使用旧 role 字段兜底: {}", e.getMessage());
            return legacyPermissions(user.getRole()).contains(permissionCode);
        }
        return false;
    }

    private Set<String> legacyPermissions(String legacyRole) {
        Set<String> permissions = new HashSet<>();
        if (legacyRole == null) {
            permissions.add(FILE_READ);
            return permissions;
        }
        if ("ADMIN".equalsIgnoreCase(legacyRole) || "SUPER_ADMIN".equalsIgnoreCase(legacyRole)) {
            permissions.addAll(ALL_PERMISSIONS);
        } else if ("TEACHER".equalsIgnoreCase(legacyRole)) {
            permissions.addAll(Arrays.asList(FILE_READ, FILE_DOWNLOAD, FILE_UPLOAD, FILE_CREATE, FILE_UPDATE, FILE_DELETE, AUDIT_VIEW));
        } else if ("STUDENT".equalsIgnoreCase(legacyRole)) {
            permissions.addAll(Arrays.asList(FILE_READ, FILE_DOWNLOAD, FILE_UPLOAD));
        } else {
            permissions.add(FILE_READ);
            permissions.add(FILE_DOWNLOAD);
        }
        return permissions;
    }

    private RbacRole findLegacyMappedRole(String legacyRole) {
        if (legacyRole == null) return null;
        String code;
        if ("ADMIN".equalsIgnoreCase(legacyRole)) {
            code = "SUPER_ADMIN";
        } else if ("TEACHER".equalsIgnoreCase(legacyRole)) {
            code = "TEACHER";
        } else if ("STUDENT".equalsIgnoreCase(legacyRole)) {
            code = "STUDENT";
        } else {
            code = legacyRole.toUpperCase();
        }
        try {
            return rbacRoleDao.findByCode(code);
        } catch (Exception e) {
            return null;
        }
    }

    @Transactional
    public void saveRole(RbacRole role) {
        if (role == null) throw new CustomException("角色不能为空");
        if (role.getCode() == null || role.getCode().trim().isEmpty()) throw new CustomException("角色编码不能为空");
        if (role.getName() == null || role.getName().trim().isEmpty()) throw new CustomException("角色名称不能为空");
        role.setCode(role.getCode().trim().toUpperCase());
        if (role.getEnabled() == null) role.setEnabled(true);
        if (role.getId() == null) {
            RbacRole exists = rbacRoleDao.findByCode(role.getCode());
            if (exists != null) throw new CustomException("角色编码已存在");
            role.setCreatedAt(DateUtil.now());
            rbacRoleDao.insertSelective(role);
        } else {
            rbacRoleDao.updateByPrimaryKeySelective(role);
        }
    }

    @Transactional
    public void deleteRole(Integer roleId) {
        if (roleId == null) return;
        rbacRolePermissionDao.deleteByRoleId(roleId);
        RbacUserRole q = new RbacUserRole();
        q.setRoleId(roleId);
        rbacUserRoleDao.delete(q);
        rbacRoleDao.deleteByPrimaryKey(roleId);
    }

    @Transactional
    public void updateRolePermissions(Integer roleId, List<Integer> permissionIds) {
        if (roleId == null) throw new CustomException("角色ID不能为空");
        rbacRolePermissionDao.deleteByRoleId(roleId);
        if (permissionIds == null) return;
        for (Integer permissionId : permissionIds) {
            if (permissionId == null) continue;
            RbacRolePermission rp = new RbacRolePermission();
            rp.setRoleId(roleId);
            rp.setPermissionId(permissionId);
            rbacRolePermissionDao.insertSelective(rp);
        }
    }

    @Transactional
    public void updateUserRoles(Integer userId, List<Integer> roleIds) {
        if (userId == null) throw new CustomException("用户ID不能为空");
        rbacUserRoleDao.deleteByUserId(userId);
        if (roleIds == null) return;
        for (Integer roleId : roleIds) {
            if (roleId == null) continue;
            RbacUserRole ur = new RbacUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            rbacUserRoleDao.insertSelective(ur);
        }
    }
}
