package com.example.common;

import cn.hutool.core.date.DateUtil;
import com.example.entity.Log;
import com.example.entity.User;
import com.example.service.LogService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

@Component
@Aspect
public class LogAspect {

    @Resource
    private LogService logService;

    @Around("@annotation(autoLog)")
    public Object doAround(ProceedingJoinPoint joinPoint, AutoLog autoLog) throws Throwable {
        // 执行目标方法
        Object result = joinPoint.proceed();

        // 记录日志
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                User user = JwtTokenUtils.getCurrentUser();
                
                Log log = new Log();
                log.setContent(autoLog.value());
                log.setTime(DateUtil.now());
                log.setIp(request.getRemoteAddr());
                if (user != null) {
                    log.setUser(user.getName());
                }
                logService.add(log);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return result;
    }
}
