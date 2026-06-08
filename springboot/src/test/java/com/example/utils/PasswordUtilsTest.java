package com.example.utils;

import com.example.exception.CustomException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilsTest {

    private static final String VALID_PASSWORD = "TestPass123!";

    @Test
    @DisplayName("encode produces BCrypt hash with $2a$ prefix")
    void encode_shouldProduceBCryptHash() {
        String hash = PasswordUtils.encode(VALID_PASSWORD);
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2a$"), "Expected BCrypt hash to start with $2a$, got: " + hash.substring(0, 7));
    }

    @Test
    @DisplayName("matches returns true for same password")
    void matches_shouldReturnTrueForSamePassword() {
        String hash = PasswordUtils.encode(VALID_PASSWORD);
        assertTrue(PasswordUtils.matches(VALID_PASSWORD, hash));
    }

    @Test
    @DisplayName("matches returns false for different password")
    void matches_shouldReturnFalseForDifferentPassword() {
        String hash = PasswordUtils.encode(VALID_PASSWORD);
        assertFalse(PasswordUtils.matches("WrongPass123!", hash));
    }

    @Test
    @DisplayName("matches returns false for null raw password")
    void matches_nullRawPassword_returnsFalse() {
        String hash = PasswordUtils.encode(VALID_PASSWORD);
        assertFalse(PasswordUtils.matches(null, hash));
    }

    @Test
    @DisplayName("matches returns false for null encoded password")
    void matches_nullEncoded_returnsFalse() {
        assertFalse(PasswordUtils.matches(VALID_PASSWORD, null));
    }

    @Test
    @DisplayName("matches returns false for blank encoded password")
    void matches_blankEncoded_returnsFalse() {
        assertFalse(PasswordUtils.matches(VALID_PASSWORD, ""));
    }

    @Test
    @DisplayName("validateStrength throws for password shorter than 8 chars")
    void validateStrength_tooShort_throws() {
        CustomException ex = assertThrows(CustomException.class,
                () -> PasswordUtils.validateStrength("Ab1!"));
        assertTrue(ex.getMsg().contains("8"));
    }

    @Test
    @DisplayName("validateStrength throws for password longer than 64 chars")
    void validateStrength_tooLong_throws() {
        String longPwd = "Ab1!" + "x".repeat(61);
        CustomException ex = assertThrows(CustomException.class,
                () -> PasswordUtils.validateStrength(longPwd));
        assertTrue(ex.getMsg().contains("64"));
    }

    @Test
    @DisplayName("validateStrength throws when missing uppercase")
    void validateStrength_missingUppercase_throws() {
        CustomException ex = assertThrows(CustomException.class,
                () -> PasswordUtils.validateStrength("testpass123!"));
        assertTrue(ex.getMsg().contains("大写字母"));
    }

    @Test
    @DisplayName("validateStrength throws when missing lowercase")
    void validateStrength_missingLowercase_throws() {
        CustomException ex = assertThrows(CustomException.class,
                () -> PasswordUtils.validateStrength("TESTPASS123!"));
        assertTrue(ex.getMsg().contains("小写字母"));
    }

    @Test
    @DisplayName("validateStrength throws when missing digit")
    void validateStrength_missingDigit_throws() {
        CustomException ex = assertThrows(CustomException.class,
                () -> PasswordUtils.validateStrength("TestPass!!!"));
        assertTrue(ex.getMsg().contains("数字"));
    }

    @Test
    @DisplayName("validateStrength throws when missing special character")
    void validateStrength_missingSpecialChar_throws() {
        CustomException ex = assertThrows(CustomException.class,
                () -> PasswordUtils.validateStrength("TestPass123"));
        assertTrue(ex.getMsg().contains("特殊字符"));
    }

    @Test
    @DisplayName("validateStrength passes for valid password")
    void validateStrength_validPasses() {
        assertDoesNotThrow(() -> PasswordUtils.validateStrength(VALID_PASSWORD));
    }

    @Test
    @DisplayName("validateStrength throws for null password")
    void validateStrength_null_throws() {
        CustomException ex = assertThrows(CustomException.class,
                () -> PasswordUtils.validateStrength(null));
        assertTrue(ex.getMsg().contains("不能为空"));
    }

    @Test
    @DisplayName("validateStrength throws for blank password")
    void validateStrength_blank_throws() {
        CustomException ex = assertThrows(CustomException.class,
                () -> PasswordUtils.validateStrength("   "));
        assertTrue(ex.getMsg().contains("不能为空"));
    }
}
