package com.example.common;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.example.entity.User;
import com.example.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Date;

@Component
public class JwtTokenUtils {

    private static UserService staticUserService;
    private static String staticJwtSecret;
    private static final Logger log = LoggerFactory.getLogger(JwtTokenUtils.class);

    @Resource
    private UserService userService;

    @Value("${security.jwt.secret}")
    private String jwtSecret;

    @PostConstruct
    public void init() {
        staticUserService = userService;
        staticJwtSecret = jwtSecret;
        if (StrUtil.isBlank(staticJwtSecret) || staticJwtSecret.length() < 32) {
            throw new IllegalStateException("security.jwt.secret 必须通过环境变量 JWT_SECRET 配置，且长度不少于32位");
        }
    }

    /**
     * 生成 token：使用独立 JWT Secret，不能再使用用户密码哈希作为签名密钥。
     */
    public static String genToken(String userId) {
        return JWT.create().withAudience(userId)
                .withIssuedAt(new Date())
                .withExpiresAt(DateUtil.offsetHour(new Date(), 2))
                .sign(Algorithm.HMAC256(staticJwtSecret));
    }

    /**
     * 获取当前登录的用户信息
     */
    public static User getCurrentUser() {
        String token = null;
        try {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
            token = request.getHeader("token");
            if (StrUtil.isBlank(token)) {
                token = request.getParameter("token");
            }
            if (StrUtil.isBlank(token)) {
                log.error("获取当前登录的token失败， token: {}", token);
                return null;
            }
            // Verify JWT signature before decoding
            JWT.require(Algorithm.HMAC256(staticJwtSecret)).build().verify(token);
            String adminId = JWT.decode(token).getAudience().get(0);
            if (staticUserService == null) {
                log.error("staticUserService is null");
                return null;
            }
            return staticUserService.findById(Integer.valueOf(adminId));
        } catch (Exception e) {
            log.error("获取当前登录的管理员信息失败, token={}", token,  e);
            return null;
        }
    }

    /**
     * 从 token 中解析出用户 id（不依赖请求环境）
     */
    public static Integer getUserIdFromToken(String token) {
        try {
            if (token == null) return null;
            JWT.require(Algorithm.HMAC256(staticJwtSecret)).build().verify(token);
            String adminId = JWT.decode(token).getAudience().get(0);
            return Integer.valueOf(adminId);
        } catch (Exception e) {
            log.error("解析 token 失败", e);
            return null;
        }
    }

    public static String getJwtSecret() {
        return staticJwtSecret;
    }
}
