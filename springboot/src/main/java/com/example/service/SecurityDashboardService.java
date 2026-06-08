package com.example.service;

import com.example.dao.FileAccessLogDao;
import com.example.dao.FileResourceDao;
import com.example.dao.RbacPermissionDao;
import com.example.dao.RbacRoleDao;
import com.example.dao.UserDao;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SecurityDashboardService {

    @Resource
    private FileResourceDao fileResourceDao;
    @Resource
    private UserDao userDao;
    @Resource
    private RbacRoleDao rbacRoleDao;
    @Resource
    private RbacPermissionDao rbacPermissionDao;
    @Resource
    private FileAccessLogDao fileAccessLogDao;

    public Map<String, Object> overview() {
        int fileTotal = zero(fileResourceDao.countActiveFiles());
        int userTotal = zero(userDao.countAllUsers());
        int roleTotal = zero(rbacRoleDao.countEnabledRoles());
        int permissionTotal = zero(rbacPermissionDao.countAllPermissions());
        int todayVisits = zero(fileAccessLogDao.countTodayVisits());
        int deniedVisits = zero(fileAccessLogDao.countDeniedVisits());
        int todayDeniedVisits = zero(fileAccessLogDao.countTodayDeniedVisits());

        List<Map<String, Object>> distribution = rbacRoleDao.findPermissionDistribution();
        for (Map<String, Object> item : distribution) {
            int count = zero(toInteger(item.get("permissionCount")));
            item.put("percent", permissionTotal == 0 ? 0 : percent(count, permissionTotal));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("fileTotal", fileTotal);
        data.put("userTotal", userTotal);
        data.put("roleTotal", roleTotal);
        data.put("permissionTotal", permissionTotal);
        data.put("todayVisits", todayVisits);
        data.put("deniedVisits", deniedVisits);
        data.put("todayDeniedVisits", todayDeniedVisits);
        data.put("recentAudits", fileAccessLogDao.findRecent(8));
        data.put("permissionDistribution", distribution);
        return data;
    }

    private int percent(int value, int total) {
        return BigDecimal.valueOf(value)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 0, RoundingMode.HALF_UP)
                .intValue();
    }

    private int zero(Integer value) {
        return value == null ? 0 : value;
    }

    private Integer toInteger(Object value) {
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).intValue();
        return Integer.valueOf(String.valueOf(value));
    }
}
