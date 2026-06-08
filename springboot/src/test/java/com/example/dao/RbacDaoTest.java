package com.example.dao;

import com.example.entity.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class RbacDaoTest {

    @Autowired private RbacRoleDao rbacRoleDao;
    @Autowired private RbacPermissionDao rbacPermissionDao;
    @Autowired private RbacRolePermissionDao rbacRolePermissionDao;
    @Autowired private RbacUserRoleDao rbacUserRoleDao;

    @Test
    @DisplayName("find all roles returns 7 seed roles")
    void findAllRoles() {
        List<RbacRole> roles = rbacRoleDao.findAllOrdered();
        assertTrue(roles.size() >= 7);
    }

    @Test
    @DisplayName("findByCode finds SUPER_ADMIN role")
    void findByCode() {
        RbacRole role = rbacRoleDao.findByCode("SUPER_ADMIN");
        assertNotNull(role);
    }

    @Test
    @DisplayName("findByUserId returns roles for test user")
    void findRolesByUserId() {
        List<RbacRole> roles = rbacRoleDao.findByUserId(1);
        assertFalse(roles.isEmpty());
    }

    @Test
    @DisplayName("find all permissions returns 9 seed permissions")
    void findAllPermissions() {
        List<RbacPermission> perms = rbacPermissionDao.findAllOrdered();
        assertTrue(perms.size() >= 9);
    }

    @Test
    @DisplayName("findByCode finds FILE_READ permission")
    void findPermissionByCode() {
        RbacPermission perm = rbacPermissionDao.findByCode("FILE_READ");
        assertNotNull(perm);
    }

    @Test
    @DisplayName("findPermissionByRoleId returns permission IDs")
    void findPermissionIdsByRoleId() {
        List<Integer> ids = rbacRolePermissionDao.findPermissionIdsByRoleId(1);
        assertFalse(ids.isEmpty());
    }

    @Test
    @DisplayName("findRoleIdsByUserId returns role IDs for test user")
    void findRoleIdsByUserId() {
        List<Integer> ids = rbacUserRoleDao.findRoleIdsByUserId(1);
        assertFalse(ids.isEmpty());
        assertTrue(ids.contains(1)); // SUPER_ADMIN role
    }

    @Test
    @DisplayName("deleteByRoleId removes all permissions for that role")
    void deleteByRoleId() {
        rbacRolePermissionDao.deleteByRoleId(7); // GUEST
        List<Integer> ids = rbacRolePermissionDao.findPermissionIdsByRoleId(7);
        assertTrue(ids.isEmpty());
    }
}
