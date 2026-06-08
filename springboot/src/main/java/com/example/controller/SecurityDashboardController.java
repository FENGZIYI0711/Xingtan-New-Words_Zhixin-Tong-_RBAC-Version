package com.example.controller;

import com.example.common.RequirePermission;
import com.example.common.Result;
import com.example.service.RbacService;
import com.example.service.SecurityDashboardService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;

@CrossOrigin
@RestController
@RequestMapping("/securityDashboard")
public class SecurityDashboardController {

    @Resource
    private SecurityDashboardService securityDashboardService;

    @GetMapping("/overview")
    @RequirePermission(RbacService.AUDIT_VIEW)
    public Result overview() {
        return Result.success(securityDashboardService.overview());
    }
}
