package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.example.common.RequirePermission;
import com.example.common.Result;
import com.example.entity.RbacRole;
import com.example.entity.User;
import com.example.service.RbacService;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

@CrossOrigin
@RestController
@RequestMapping("/rbac")
public class RbacController {

    @Resource
    private RbacService rbacService;

    @GetMapping("/me")
    public Result me() {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) return Result.error("请先登录");
        return Result.success(rbacService.currentAccess(user));
    }

    @GetMapping("/roles")
    @RequirePermission(RbacService.ROLE_MANAGE)
    public Result roles() {
        return Result.success(rbacService.findRoles());
    }

    @PostMapping("/roles")
    @RequirePermission(RbacService.ROLE_MANAGE)
    public Result saveRole(@RequestBody RbacRole role) {
        rbacService.saveRole(role);
        return Result.success();
    }

    @DeleteMapping("/roles/{id}")
    @RequirePermission(RbacService.ROLE_MANAGE)
    public Result deleteRole(@PathVariable Integer id) {
        rbacService.deleteRole(id);
        return Result.success();
    }

    @GetMapping("/permissions")
    @RequirePermission(RbacService.PERMISSION_MANAGE)
    public Result permissions() {
        return Result.success(rbacService.findPermissions());
    }

    @GetMapping("/roles/{id}/permissions")
    @RequirePermission(RbacService.PERMISSION_MANAGE)
    public Result rolePermissionIds(@PathVariable Integer id) {
        return Result.success(rbacService.findPermissionIdsByRoleId(id));
    }

    @PutMapping("/roles/{id}/permissions")
    @RequirePermission(RbacService.PERMISSION_MANAGE)
    public Result updateRolePermissions(@PathVariable Integer id, @RequestBody List<Integer> permissionIds) {
        rbacService.updateRolePermissions(id, permissionIds);
        return Result.success();
    }

    @GetMapping("/users/{userId}/roles")
    @RequirePermission(RbacService.ROLE_MANAGE)
    public Result userRoleIds(@PathVariable Integer userId) {
        return Result.success(rbacService.findRoleIdsByUserId(userId));
    }

    @PutMapping("/users/{userId}/roles")
    @RequirePermission(RbacService.ROLE_MANAGE)
    public Result updateUserRoles(@PathVariable Integer userId, @RequestBody List<Integer> roleIds) {
        rbacService.updateUserRoles(userId, roleIds);
        return Result.success();
    }
}
