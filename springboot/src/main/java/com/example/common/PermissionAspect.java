package com.example.common;

import com.example.entity.User;
import com.example.exception.CustomException;
import com.example.service.RbacService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

@Component
@Aspect
public class PermissionAspect {

    @Resource
    private RbacService rbacService;

    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, RequirePermission requirePermission) throws Throwable {
        User user = JwtTokenUtils.getCurrentUser();
        if (user == null) {
            throw new CustomException("请先登录");
        }
        String permission = requirePermission.value();
        if (!rbacService.hasPermission(user, permission)) {
            throw new CustomException("权限不足，缺少权限：" + permission);
        }
        return joinPoint.proceed();
    }
}
