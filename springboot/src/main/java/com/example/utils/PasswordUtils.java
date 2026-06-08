package com.example.utils;

import com.example.exception.CustomException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码安全工具：使用 BCrypt 存储密码，并集中做密码强度校验。
 */
public final class PasswordUtils {

    private static final int BCRYPT_STRENGTH = 12;
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(BCRYPT_STRENGTH);

    private PasswordUtils() {
    }

    public static String encode(String rawPassword) {
        validateStrength(rawPassword);
        return ENCODER.encode(rawPassword);
    }

    public static boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null || encodedPassword.isBlank()) {
            return false;
        }
        return ENCODER.matches(rawPassword, encodedPassword);
    }

    public static void validateStrength(String password) {
        if (password == null || password.isBlank()) {
            throw new CustomException("密码不能为空");
        }
        if (password.length() < 8 || password.length() > 64) {
            throw new CustomException("密码长度必须为8-64位");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new CustomException("密码必须包含至少1个大写字母");
        }
        if (!password.matches(".*[a-z].*")) {
            throw new CustomException("密码必须包含至少1个小写字母");
        }
        if (!password.matches(".*\\d.*")) {
            throw new CustomException("密码必须包含至少1个数字");
        }
        if (!password.matches(".*[^A-Za-z0-9].*")) {
            throw new CustomException("密码必须包含至少1个特殊字符");
        }
    }
}
