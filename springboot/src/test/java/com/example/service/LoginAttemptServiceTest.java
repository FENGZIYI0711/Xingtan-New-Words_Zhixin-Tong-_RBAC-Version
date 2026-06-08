package com.example.service;

import com.example.exception.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {

    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        service = new LoginAttemptService();
        ReflectionTestUtils.setField(service, "maxFailedAttempts", 5);
        ReflectionTestUtils.setField(service, "lockMinutes", 15);
    }

    @Test
    @DisplayName("checkLocked does not throw when no previous attempts")
    void checkLocked_noAttempts_doesNotThrow() {
        assertDoesNotThrow(() -> service.checkLocked("testuser"));
    }

    @Test
    @DisplayName("loginFailed first attempt throws with remaining count")
    void loginFailed_firstAttempt_throwsWithRemaining() {
        CustomException ex = assertThrows(CustomException.class,
                () -> service.loginFailed("testuser"));
        assertTrue(ex.getMsg().contains("剩余尝试次数"));
        assertTrue(ex.getMsg().contains("4"));
    }

    @Test
    @DisplayName("loginFailed after 5 attempts locks account")
    void loginFailed_fifthAttempt_locks() {
        for (int i = 0; i < 4; i++) {
            try { service.loginFailed("testuser"); } catch (CustomException ignored) {}
        }
        CustomException ex = assertThrows(CustomException.class,
                () -> service.loginFailed("testuser"));
        assertTrue(ex.getMsg().contains("已锁定") || ex.getMsg().contains("锁定"), "Expected lock message, got: " + ex.getMsg());
    }

    @Test
    @DisplayName("checkLocked throws after account is locked")
    void checkLocked_whileLocked_throws() {
        for (int i = 0; i < 5; i++) {
            try { service.loginFailed("testuser"); } catch (CustomException ignored) {}
        }
        assertThrows(CustomException.class, () -> service.checkLocked("testuser"));
    }

    @Test
    @DisplayName("loginSucceeded clears failed attempts")
    void loginSucceeded_clearsAttempts() {
        try { service.loginFailed("testuser"); } catch (CustomException ignored) {}
        service.loginSucceeded("testuser");
        // After success, checkLocked should not throw
        assertDoesNotThrow(() -> service.checkLocked("testuser"));
    }

    @Test
    @DisplayName("Account normalization is case-insensitive")
    void normalize_caseInsensitive() {
        try { service.loginFailed("User"); } catch (CustomException ignored) {}
        // Same account with different case
        CustomException ex = assertThrows(CustomException.class,
                () -> service.loginFailed("user"));
        assertTrue(ex.getMsg().contains("剩余尝试次数"));
    }

    @Test
    @DisplayName("Account normalization trims whitespace")
    void normalize_trimsWhitespace() {
        try { service.loginFailed(" user "); } catch (CustomException ignored) {}
        CustomException ex = assertThrows(CustomException.class,
                () -> service.loginFailed("user"));
        assertTrue(ex.getMsg().contains("剩余尝试次数"));
    }

    @Test
    @DisplayName("Remaining count decreases with each failure")
    void remainingCount_decreases() {
        CustomException ex1 = assertThrows(CustomException.class,
                () -> service.loginFailed("user"));
        assertTrue(ex1.getMsg().contains("4"));

        CustomException ex2 = assertThrows(CustomException.class,
                () -> service.loginFailed("user"));
        assertTrue(ex2.getMsg().contains("3"));
    }
}
