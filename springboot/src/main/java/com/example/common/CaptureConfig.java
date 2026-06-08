package com.example.common;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CaptureConfig {

    private static final Map<String, CaptchaEntry> CAPTURE_MAP = new ConcurrentHashMap<>();

    private static final long CAPTCHA_TTL_MS = 5 * 60 * 1000; // 5 minutes

    public static void put(String key, String code) {
        CAPTURE_MAP.put(key, new CaptchaEntry(code, System.currentTimeMillis()));
    }

    public static String get(String key) {
        CaptchaEntry entry = CAPTURE_MAP.get(key);
        if (entry == null || System.currentTimeMillis() - entry.timestamp > CAPTCHA_TTL_MS) {
            CAPTURE_MAP.remove(key);
            return null;
        }
        return entry.code;
    }

    public static void remove(String key) {
        CAPTURE_MAP.remove(key);
    }

    @Scheduled(fixedRate = 60_000)
    public void cleanup() {
        long cutoff = System.currentTimeMillis() - CAPTCHA_TTL_MS;
        CAPTURE_MAP.values().removeIf(entry -> entry.timestamp < cutoff);
    }

    private static class CaptchaEntry {
        final String code;
        final long timestamp;

        CaptchaEntry(String code, long timestamp) {
            this.code = code;
            this.timestamp = timestamp;
        }
    }
}
