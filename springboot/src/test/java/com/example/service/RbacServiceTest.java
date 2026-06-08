package com.example.service;

import com.example.dao.*;
import com.example.entity.*;
import com.example.exception.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class RbacServiceTest {

    @Mock private RbacRoleDao rbacRoleDao;
    @Mock private RbacPermissionDao rbacPermissionDao;
    @Mock private RbacUserRoleDao rbacUserRoleDao;
    @Mock private RbacRolePermissionDao rbacRolePermissionDao;
    @Mock private FileResourcePermissionDao frpDao;
    @InjectMocks private RbacService rbacService;

    private User adminUser;
    private User teacherUser;
    private User studentUser;
    private User guestUser;
    private User nullRoleUser;

    @BeforeEach
    void setUp() {
        adminUser = new User(); adminUser.setId(1); adminUser.setRole("ADMIN");
        teacherUser = new User(); teacherUser.setId(2); teacherUser.setRole("TEACHER");
        studentUser = new User(); studentUser.setId(3); studentUser.setRole("STUDENT");
        guestUser = new User(); guestUser.setId(4); guestUser.setRole("GUEST");
        nullRoleUser = new User(); nullRoleUser.setId(5); nullRoleUser.setRole(null);
    }

    @Nested
    @DisplayName("hasPermission tests")
    class HasPermissionTests {

        @Test
        @DisplayName("null user returns false")
        void hasPermission_nullUser_returnsFalse() {
            assertFalse(rbacService.hasPermission(null, "FILE_READ"));
        }

        @Test
        @DisplayName("null permission code returns false")
        void hasPermission_nullCode_returnsFalse() {
            assertFalse(rbacService.hasPermission(adminUser, null));
        }

        @Test
        @DisplayName("ADMIN role has all permissions (legacy)")
        void hasPermission_admin_hasAll() {
            assertTrue(rbacService.hasPermission(adminUser, "FILE_READ"));
            assertTrue(rbacService.hasPermission(adminUser, "FILE_DOWNLOAD"));
            assertTrue(rbacService.hasPermission(adminUser, "FILE_UPLOAD"));
            assertTrue(rbacService.hasPermission(adminUser, "ROLE_MANAGE"));
            assertTrue(rbacService.hasPermission(adminUser, "PERMISSION_MANAGE"));
            assertTrue(rbacService.hasPermission(adminUser, "AUDIT_VIEW"));
        }

        @Test
        @DisplayName("TEACHER role has file and audit permissions")
        void hasPermission_teacher() {
            assertTrue(rbacService.hasPermission(teacherUser, "FILE_READ"));
            assertTrue(rbacService.hasPermission(teacherUser, "FILE_DOWNLOAD"));
            assertTrue(rbacService.hasPermission(teacherUser, "FILE_UPLOAD"));
            assertTrue(rbacService.hasPermission(teacherUser, "FILE_DELETE"));
            assertTrue(rbacService.hasPermission(teacherUser, "AUDIT_VIEW"));
            assertFalse(rbacService.hasPermission(teacherUser, "ROLE_MANAGE"));
            assertFalse(rbacService.hasPermission(teacherUser, "PERMISSION_MANAGE"));
        }

        @Test
        @DisplayName("STUDENT role has limited permissions")
        void hasPermission_student() {
            assertTrue(rbacService.hasPermission(studentUser, "FILE_READ"));
            assertTrue(rbacService.hasPermission(studentUser, "FILE_DOWNLOAD"));
            assertTrue(rbacService.hasPermission(studentUser, "FILE_UPLOAD"));
            assertFalse(rbacService.hasPermission(studentUser, "FILE_DELETE"));
            assertFalse(rbacService.hasPermission(studentUser, "AUDIT_VIEW"));
            assertFalse(rbacService.hasPermission(studentUser, "ROLE_MANAGE"));
        }

        @Test
        @DisplayName("GUEST role has read and download only")
        void hasPermission_guest() {
            assertTrue(rbacService.hasPermission(guestUser, "FILE_READ"));
            assertTrue(rbacService.hasPermission(guestUser, "FILE_DOWNLOAD"));
            assertFalse(rbacService.hasPermission(guestUser, "FILE_UPLOAD"));
            assertFalse(rbacService.hasPermission(guestUser, "ROLE_MANAGE"));
        }

        @Test
        @DisplayName("null role has FILE_READ only")
        void hasPermission_nullRole() {
            assertTrue(rbacService.hasPermission(nullRoleUser, "FILE_READ"));
            assertFalse(rbacService.hasPermission(nullRoleUser, "FILE_DOWNLOAD"));
        }

        @Test
        @DisplayName("hasPermission uses RBAC table when roleIds exist")
        void hasPermission_fromRbacTable() {
            when(rbacUserRoleDao.findRoleIdsByUserId(anyInt())).thenReturn(List.of(1));
            when(rbacPermissionDao.findByUserId(anyInt())).thenReturn(List.of(new RbacPermission() {{
                setCode("FILE_READ");
            }}, new RbacPermission() {{
                setCode("FILE_DOWNLOAD");
            }}));

            assertTrue(rbacService.hasPermission(teacherUser, "FILE_READ"));
            assertFalse(rbacService.hasPermission(teacherUser, "ROLE_MANAGE"));
        }

        @Test
        @DisplayName("hasPermission falls back to legacy on DAO exception")
        void hasPermission_fallbackOnDaoException() {
            when(rbacUserRoleDao.findRoleIdsByUserId(anyInt())).thenThrow(new RuntimeException("DB error"));
            // Should fall back to legacy role mapping
            assertTrue(rbacService.hasPermission(adminUser, "FILE_READ"));
        }
    }

    @Nested
    @DisplayName("isSuperAdmin tests")
    class IsSuperAdminTests {

        @Test
        @DisplayName("User with role=ADMIN is super admin")
        void isSuperAdmin_adminRole() {
            assertTrue(rbacService.isSuperAdmin(adminUser));
        }

        @Test
        @DisplayName("User with role=SUPER_ADMIN is super admin")
        void isSuperAdmin_superAdminRole() {
            User user = new User(); user.setRole("SUPER_ADMIN");
            assertTrue(rbacService.isSuperAdmin(user));
        }

        @Test
        @DisplayName("User with SUPER_ADMIN in RBAC table is super admin")
        void isSuperAdmin_viaRbacTable() {
            when(rbacUserRoleDao.findRoleIdsByUserId(anyInt())).thenReturn(List.of(1));
            RbacRole superAdminRole = new RbacRole();
            superAdminRole.setCode("SUPER_ADMIN");
            when(rbacRoleDao.findByUserId(anyInt())).thenReturn(List.of(superAdminRole));

            User user = new User(); user.setId(100); user.setRole("USER");
            assertTrue(rbacService.isSuperAdmin(user));
        }

        @Test
        @DisplayName("Student is not super admin")
        void isSuperAdmin_student() {
            assertFalse(rbacService.isSuperAdmin(studentUser));
        }

        @Test
        @DisplayName("Null user is not super admin")
        void isSuperAdmin_nullUser() {
            assertFalse(rbacService.isSuperAdmin(null));
        }
    }

    @Nested
    @DisplayName("CRUD tests")
    class CrudTests {

        @Test
        @DisplayName("saveRole with null throws")
        void saveRole_null_throws() {
            assertThrows(CustomException.class, () -> rbacService.saveRole(null));
        }

        @Test
        @DisplayName("saveRole with empty code throws")
        void saveRole_emptyCode_throws() {
            RbacRole role = new RbacRole();
            role.setCode("");
            assertThrows(CustomException.class, () -> rbacService.saveRole(role));
        }

        @Test
        @DisplayName("saveRole with duplicate code throws")
        void saveRole_duplicateCode_throws() {
            RbacRole role = new RbacRole();
            role.setCode("NEW_ROLE"); role.setName("New Role");
            when(rbacRoleDao.findByCode("NEW_ROLE")).thenReturn(new RbacRole());
            assertThrows(CustomException.class, () -> rbacService.saveRole(role));
        }

        @Test
        @DisplayName("saveRole success inserts new role")
        void saveRole_success() {
            RbacRole role = new RbacRole();
            role.setCode("NEW_ROLE"); role.setName("New Role");
            when(rbacRoleDao.findByCode("NEW_ROLE")).thenReturn(null);
            when(rbacRoleDao.insertSelective(any(RbacRole.class))).thenReturn(1);

            assertDoesNotThrow(() -> rbacService.saveRole(role));
            verify(rbacRoleDao).insertSelective(any(RbacRole.class));
        }

        @Test
        @DisplayName("updateRolePermissions replaces all permissions")
        void updateRolePermissions_replacesAll() {
            rbacService.updateRolePermissions(1, List.of(1, 2, 3));
            verify(rbacRolePermissionDao).deleteByRoleId(1);
            verify(rbacRolePermissionDao, times(3)).insertSelective(any());
        }

        @Test
        @DisplayName("deleteRole cascades deletion")
        void deleteRole_cascades() {
            rbacService.deleteRole(1);
            verify(rbacRolePermissionDao).deleteByRoleId(1);
            verify(rbacRoleDao).deleteByPrimaryKey(1);
        }

        @Test
        @DisplayName("updateUserRoles replaces all user roles")
        void updateUserRoles_replacesAll() {
            rbacService.updateUserRoles(1, List.of(1, 2));
            verify(rbacUserRoleDao).deleteByUserId(1);
            verify(rbacUserRoleDao, times(2)).insertSelective(any());
        }
    }
}
