package com.example.service;

import com.example.exception.CustomException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败锁定：按登录账号维度计数。
 * 如需分布式部署，可替换为 Redis 存储。
 */
@Service
public class LoginAttemptService {

    @Value("${security.login.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${security.login.lock-minutes:15}")
    private long lockMinutes;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public void checkLocked(String account) {
        String key = normalize(account);
        Attempt attempt = attempts.get(key);
        if (attempt == null || attempt.lockedUntil == null) {
            return;
        }
        Instant now = Instant.now();
        if (now.isBefore(attempt.lockedUntil)) {
            long remainMinutes = Math.max(1, Duration.between(now, attempt.lockedUntil).toMinutes() + 1);
            throw new CustomException("登录失败次数过多，账号已锁定，请" + remainMinutes + "分钟后再试");
        }
        attempts.remove(key);
    }

    public void loginSucceeded(String account) {
        attempts.remove(normalize(account));
    }

    public void loginFailed(String account) {
        String key = normalize(account);
        Attempt attempt = attempts.computeIfAbsent(key, k -> new Attempt());
        attempt.failedCount++;
        if (attempt.failedCount >= maxFailedAttempts) {
            attempt.lockedUntil = Instant.now().plus(Duration.ofMinutes(lockMinutes));
            throw new CustomException("登录失败次数过多，账号已锁定，请" + lockMinutes + "分钟后再试");
        }
        int remaining = maxFailedAttempts - attempt.failedCount;
        throw new CustomException("学号/工号或密码输入错误，剩余尝试次数：" + remaining);
    }

    private String normalize(String account) {
        return account == null ? "" : account.trim().toLowerCase();
    }

    private static class Attempt {
        private int failedCount;
        private Instant lockedUntil;
    }
}
