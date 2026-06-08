package com.example.service;

import com.example.common.JwtTokenUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenUtilsTest {

    private static final String TEST_SECRET = "TestJwtSecretForTokenTest2026!";
    private static String originalJwtSecret;

    @BeforeAll
    static void setUp() {
        originalJwtSecret = JwtTokenUtils.getJwtSecret();
        ReflectionTestUtils.setField(JwtTokenUtils.class, "staticJwtSecret", TEST_SECRET);
    }

    @AfterAll
    static void restoreJwtSecret() {
        ReflectionTestUtils.setField(JwtTokenUtils.class, "staticJwtSecret", originalJwtSecret);
    }

    @Test
    @DisplayName("genToken produces non-null token string")
    void genToken_producesNonNullToken() {
        String token = JwtTokenUtils.genToken("123");
        assertNotNull(token);
        assertTrue(token.length() > 20);
    }

    @Test
    @DisplayName("getUserIdFromToken extracts correct userId from valid token")
    void getUserIdFromToken_valid() {
        String token = JwtTokenUtils.genToken("42");
        Integer userId = JwtTokenUtils.getUserIdFromToken(token);
        assertEquals(42, userId);
    }

    @Test
    @DisplayName("getUserIdFromToken returns null for null token")
    void getUserIdFromToken_nullToken() {
        assertNull(JwtTokenUtils.getUserIdFromToken(null));
    }

    @Test
    @DisplayName("getUserIdFromToken returns null for tampered token")
    void getUserIdFromToken_tampered() {
        String token = JwtTokenUtils.genToken("99");
        String tamperedToken = token.substring(0, token.length() - 5) + "xxxxx";
        assertNull(JwtTokenUtils.getUserIdFromToken(tamperedToken));
    }

    @Test
    @DisplayName("getJwtSecret returns the configured secret")
    void getJwtSecret() {
        assertEquals(TEST_SECRET, JwtTokenUtils.getJwtSecret());
    }
}
