package com.example.service;

import com.example.dao.*;
import com.example.entity.*;
import com.example.exception.CustomException;
import jakarta.servlet.http.HttpServletRequest;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class FileResourceServiceTest {

    @Mock private FileResourceDao fileResourceDao;
    @Mock private FileAccessLogDao fileAccessLogDao;
    @Mock private FileResourcePermissionDao frpDao;
    @Mock private FileShareLinkDao fileShareLinkDao;
    @Mock private RbacService rbacService;
    @Mock private AuditChainService auditChainService;
    @InjectMocks private FileResourceService service;

    private User adminUser;
    private User ownerUser;
    private User studentUser;
    private User otherUser;
    private FileResource folderResource;
    private FileResource fileResource;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        adminUser = new User(); adminUser.setId(1); adminUser.setRole("ADMIN");
        ownerUser = new User(); ownerUser.setId(10); ownerUser.setRole("USER"); ownerUser.setName("Owner");
        studentUser = new User(); studentUser.setId(2); studentUser.setRole("STUDENT");
        otherUser = new User(); otherUser.setId(99); otherUser.setRole("GUEST");

        folderResource = new FileResource();
        folderResource.setId(1); folderResource.setName("folder"); folderResource.setType("FOLDER");
        folderResource.setOwnerId(10);

        fileResource = new FileResource();
        fileResource.setId(2); fileResource.setName("file.txt"); fileResource.setType("FILE");
        fileResource.setOwnerId(10); fileResource.setParentId(1);

        request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
    }

    @Nested
    @DisplayName("canAccess tests")
    class CanAccessTests {

        @Test
        @DisplayName("null resource returns false")
        void canAccess_nullResource() {
            assertFalse(service.canAccess(null, adminUser, "FILE_READ"));
        }

        @Test
        @DisplayName("null user returns false")
        void canAccess_nullUser() {
            assertFalse(service.canAccess(fileResource, null, "FILE_READ"));
        }

        @Test
        @DisplayName("super admin always has access")
        void canAccess_superAdmin() {
            when(rbacService.isSuperAdmin(adminUser)).thenReturn(true);
            assertTrue(service.canAccess(fileResource, adminUser, "FILE_DELETE"));
        }

        @Test
        @DisplayName("owner always has access")
        void canAccess_owner() {
            when(rbacService.isSuperAdmin(ownerUser)).thenReturn(false);
            assertTrue(service.canAccess(fileResource, ownerUser, "FILE_DELETE"));
        }

        @Test
        @DisplayName("no ACL uses global RBAC permission - granted")
        void canAccess_noAcl_globalGranted() {
            when(rbacService.isSuperAdmin(studentUser)).thenReturn(false);
            when(frpDao.findByResourceId(anyInt())).thenReturn(Collections.emptyList());
            when(rbacService.hasPermission(studentUser, "FILE_READ")).thenReturn(true);

            assertTrue(service.canAccess(fileResource, studentUser, "FILE_READ"));
        }

        @Test
        @DisplayName("no ACL uses global RBAC permission - denied")
        void canAccess_noAcl_globalDenied() {
            when(rbacService.isSuperAdmin(studentUser)).thenReturn(false);
            when(frpDao.findByResourceId(anyInt())).thenReturn(Collections.emptyList());
            when(rbacService.hasPermission(studentUser, "FILE_DELETE")).thenReturn(false);

            assertFalse(service.canAccess(fileResource, studentUser, "FILE_DELETE"));
        }
    }

    @Nested
    @DisplayName("Share link tests")
    class ShareLinkTests {

        @Test
        @DisplayName("createShare on folder throws")
        void createShare_folderType_throws() {
            when(fileResourceDao.findActiveById(1)).thenReturn(folderResource);
            assertThrows(CustomException.class,
                    () -> service.createShare(1, new HashMap<>(), adminUser, request));
        }

        @Test
        @DisplayName("resolveShareDownload with expired link throws")
        void resolveShareDownload_expired_throws() {
            FileShareLink expiredLink = new FileShareLink();
            expiredLink.setId(99); expiredLink.setResourceId(2);
            expiredLink.setEnabled(true); expiredLink.setExpireAt("2020-01-01 00:00:00");
            expiredLink.setMaxDownloads(0); expiredLink.setAllowAnonymous(true);

            when(fileShareLinkDao.findByToken("expired-token")).thenReturn(expiredLink);

            assertThrows(CustomException.class,
                    () -> service.resolveShareDownload("expired-token", null, request));
        }

        @Test
        @DisplayName("resolveShareDownload with disabled link throws")
        void resolveShareDownload_disabled_throws() {
            FileShareLink disabledLink = new FileShareLink();
            disabledLink.setId(99); disabledLink.setResourceId(2);
            disabledLink.setEnabled(false); disabledLink.setAllowAnonymous(true);

            when(fileShareLinkDao.findByToken("disabled-token")).thenReturn(disabledLink);

            assertThrows(CustomException.class,
                    () -> service.resolveShareDownload("disabled-token", null, request));
        }

        @Test
        @DisplayName("resolveShareDownload with download limit exceeded throws")
        void resolveShareDownload_limitExceeded_throws() {
            FileShareLink limitLink = new FileShareLink();
            limitLink.setId(99); limitLink.setResourceId(2);
            limitLink.setEnabled(true); limitLink.setMaxDownloads(5);
            limitLink.setDownloadCount(5); limitLink.setAllowAnonymous(true);

            when(fileShareLinkDao.findByToken("limit-token")).thenReturn(limitLink);

            assertThrows(CustomException.class,
                    () -> service.resolveShareDownload("limit-token", null, request));
        }

        @Test
        @DisplayName("resolveShareDownload with wrong access code throws")
        void resolveShareDownload_wrongAccessCode_throws() {
            FileShareLink link = new FileShareLink();
            link.setId(99); link.setResourceId(2);
            link.setEnabled(true); link.setAccessCode("9999");
            link.setMaxDownloads(0); link.setAllowAnonymous(true);

            when(fileShareLinkDao.findByToken("code-token")).thenReturn(link);

            assertThrows(CustomException.class,
                    () -> service.resolveShareDownload("code-token", "wrong", request));
        }
    }

    @Nested
    @DisplayName("Recycle bin tests")
    class RecycleBinTests {

        @Test
        @DisplayName("delete soft-deletes resource")
        void delete_softDelete() {
            when(fileResourceDao.findActiveById(2)).thenReturn(fileResource);
            when(frpDao.findByResourceId(anyInt())).thenReturn(Collections.emptyList());
            when(rbacService.isSuperAdmin(adminUser)).thenReturn(true);

            assertDoesNotThrow(() -> service.delete(2, adminUser, request));
        }

        @Test
        @DisplayName("restore brings back soft-deleted resource")
        void restore() {
            FileResource deleted = new FileResource();
            deleted.setId(2); deleted.setName("file.txt"); deleted.setType("FILE");
            deleted.setOwnerId(10); deleted.setDeleted(true); deleted.setParentId(1);

            when(fileResourceDao.findAnyById(2)).thenReturn(deleted);
            when(frpDao.findByResourceId(anyInt())).thenReturn(Collections.emptyList());
            when(rbacService.hasPermission(any(User.class), anyString())).thenReturn(true);

            assertDoesNotThrow(() -> service.restore(2, adminUser, request));
        }

        @Test
        @DisplayName("restore on non-deleted resource throws")
        void restore_notDeleted_throws() {
            when(fileResourceDao.findAnyById(2)).thenReturn(fileResource);

            assertThrows(CustomException.class,
                    () -> service.restore(2, adminUser, request));
        }

        @Test
        @DisplayName("purge permanently deletes resource")
        void purge() {
            FileResource deleted = new FileResource();
            deleted.setId(2); deleted.setName("file.txt"); deleted.setType("FILE");
            deleted.setOwnerId(10); deleted.setDeleted(true); deleted.setStoragePath("/tmp/test.txt");

            when(fileResourceDao.findAnyById(2)).thenReturn(deleted);
            when(frpDao.findByResourceId(anyInt())).thenReturn(Collections.emptyList());
            when(rbacService.hasPermission(any(User.class), anyString())).thenReturn(true);

            assertDoesNotThrow(() -> service.purge(2, adminUser, request));
        }
    }

    @Nested
    @DisplayName("ACL tests")
    class AclTests {

        @Test
        @DisplayName("saveAcl without permission throws")
        void saveAcl_noPermission_throws() {
            when(rbacService.isSuperAdmin(otherUser)).thenReturn(false);
            when(rbacService.hasPermission(otherUser, "PERMISSION_MANAGE")).thenReturn(false);

            assertThrows(CustomException.class,
                    () -> service.saveAcl(2, List.of(), otherUser, request));
        }
    }
}
