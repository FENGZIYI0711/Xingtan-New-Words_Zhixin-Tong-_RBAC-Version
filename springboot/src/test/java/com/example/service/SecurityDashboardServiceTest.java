package com.example.service;

import com.example.dao.*;
import com.example.entity.FileAccessLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class SecurityDashboardServiceTest {

    @Mock private FileResourceDao fileResourceDao;
    @Mock private UserDao userDao;
    @Mock private RbacRoleDao rbacRoleDao;
    @Mock private RbacPermissionDao rbacPermissionDao;
    @Mock private FileAccessLogDao fileAccessLogDao;
    @InjectMocks private SecurityDashboardService securityDashboardService;

    @BeforeEach
    void setUp() {
        when(fileResourceDao.countActiveFiles()).thenReturn(100);
        when(userDao.countAllUsers()).thenReturn(50);
        when(rbacRoleDao.countEnabledRoles()).thenReturn(7);
        when(rbacPermissionDao.countAllPermissions()).thenReturn(9);
        when(fileAccessLogDao.countTodayVisits()).thenReturn(25);
        when(fileAccessLogDao.countDeniedVisits()).thenReturn(10);
        when(fileAccessLogDao.countTodayDeniedVisits()).thenReturn(3);

        List<FileAccessLog> recentLogs = new ArrayList<>(List.of(new FileAccessLog(), new FileAccessLog()));
        lenient().when(fileAccessLogDao.findRecent(8)).thenReturn(recentLogs);

        Map<String, Object> distEntry = new HashMap<>();
        distEntry.put("roleName", "SUPER_ADMIN");
        distEntry.put("permissionCount", 9);
        distEntry.put("percentage", 100.0);
        List<Map<String, Object>> distributions = new ArrayList<>(List.of(distEntry));
        lenient().when(rbacRoleDao.findPermissionDistribution()).thenReturn(distributions);
    }

    @Test
    @DisplayName("overview returns all required metrics")
    void overview_returnsAllMetrics() {
        Map<String, Object> result = securityDashboardService.overview();

        assertNotNull(result);
        assertEquals(100, result.get("fileTotal"));
        assertEquals(50, result.get("userTotal"));
        assertEquals(7, result.get("roleTotal"));
        assertEquals(9, result.get("permissionTotal"));
        assertEquals(25, result.get("todayVisits"));
        assertEquals(10, result.get("deniedVisits"));
        assertEquals(3, result.get("todayDeniedVisits"));
    }

    @Test
    @DisplayName("overview returns recent audits list")
    void overview_returnsRecentAudits() {
        Map<String, Object> result = securityDashboardService.overview();
        assertNotNull(result.get("recentAudits"));
    }

    @Test
    @DisplayName("overview returns permission distribution")
    void overview_returnsPermissionDistribution() {
        Map<String, Object> result = securityDashboardService.overview();
        assertNotNull(result.get("permissionDistribution"));
    }
}
