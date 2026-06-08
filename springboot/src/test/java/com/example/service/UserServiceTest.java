package com.example.service;

import com.example.common.JwtTokenUtils;
import com.example.dao.UserDao;
import com.example.entity.User;
import com.example.exception.CustomException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserDao userDao;
    @Mock private LoginAttemptService loginAttemptService;
    @InjectMocks private UserService userService;

    private User testUser;
    private static final String TEST_PASSWORD = "TestPass123!";
    private static final String TEST_JWT_SECRET = "TestJwtSecretForUserServiceTest2026!";
    private static String originalJwtSecret;

    @BeforeAll
    static void setUpJwtSecret() {
        originalJwtSecret = JwtTokenUtils.getJwtSecret();
        ReflectionTestUtils.setField(JwtTokenUtils.class, "staticJwtSecret", TEST_JWT_SECRET);
    }

    @AfterAll
    static void restoreJwtSecret() {
        ReflectionTestUtils.setField(JwtTokenUtils.class, "staticJwtSecret", originalJwtSecret);
    }

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1);
        testUser.setName("testuser");
        testUser.setStudentId("test001");
        testUser.setPassword("$2a$12$f6QNW2MQwyK69TgAt0tKMudVe/ukDc5gdTllY.hpUMwDJR1qrElSW");
        testUser.setRole("ADMIN");
    }

    @Test
    @DisplayName("Login success returns user with token")
    void login_success() {
        User loginRequest = new User();
        loginRequest.setStudentId("test001");
        loginRequest.setPassword(TEST_PASSWORD);

        when(userDao.findByStudentId("test001")).thenReturn(testUser);

        User result = userService.login(loginRequest);

        assertNotNull(result);
        assertNotNull(result.getToken(), "Token should not be null on successful login");
        verify(loginAttemptService).loginSucceeded("test001");
    }

    @Test
    @DisplayName("Login fails when user not found")
    void login_userNotFound() {
        User loginRequest = new User();
        loginRequest.setStudentId("unknown001");
        loginRequest.setPassword(TEST_PASSWORD);

        when(userDao.findByStudentId("unknown001")).thenReturn(null);

        CustomException ex = assertThrows(CustomException.class,
                () -> userService.login(loginRequest));
        assertTrue(ex.getMsg().contains("错误"));
        verify(loginAttemptService).loginFailed("unknown001");
    }

    @Test
    @DisplayName("Login fails when password is wrong")
    void login_wrongPassword() {
        User loginRequest = new User();
        loginRequest.setStudentId("test001");
        loginRequest.setPassword("WrongPass123!");

        when(userDao.findByStudentId("test001")).thenReturn(testUser);

        CustomException ex = assertThrows(CustomException.class,
                () -> userService.login(loginRequest));
        assertTrue(ex.getMsg().contains("错误"));
        verify(loginAttemptService).loginFailed("test001");
    }

    @Test
    @DisplayName("Login fails when account is locked")
    void login_lockedAccount() {
        User loginRequest = new User();
        loginRequest.setStudentId("test001");
        loginRequest.setPassword(TEST_PASSWORD);

        doThrow(new CustomException("账号已锁定")).when(loginAttemptService).checkLocked("test001");

        CustomException ex = assertThrows(CustomException.class,
                () -> userService.login(loginRequest));
        assertTrue(ex.getMsg().contains("锁定"));
    }

    @Test
    @DisplayName("Login throws when studentId is null")
    void login_nullStudentId() {
        User loginRequest = new User();
        loginRequest.setPassword(TEST_PASSWORD);

        CustomException ex = assertThrows(CustomException.class,
                () -> userService.login(loginRequest));
        assertTrue(ex.getMsg().contains("学号"));
    }

    @Test
    @DisplayName("Login throws when password is null")
    void login_nullPassword() {
        User loginRequest = new User();
        loginRequest.setStudentId("test001");

        CustomException ex = assertThrows(CustomException.class,
                () -> userService.login(loginRequest));
        assertTrue(ex.getMsg().contains("密码"));
    }

    @Test
    @DisplayName("Register throws for duplicate name")
    void add_duplicateName() {
        User newUser = new User();
        newUser.setName("testuser");
        newUser.setStudentId("new001");
        newUser.setPassword(TEST_PASSWORD);

        when(userDao.findByName("testuser")).thenReturn(testUser);

        assertThrows(CustomException.class, () -> userService.add(newUser));
    }

    @Test
    @DisplayName("Register throws for duplicate studentId")
    void add_duplicateStudentId() {
        User newUser = new User();
        newUser.setName("newname");
        newUser.setStudentId("test001");
        newUser.setPassword(TEST_PASSWORD);

        when(userDao.findByName("newname")).thenReturn(null);
        when(userDao.findByStudentId("test001")).thenReturn(testUser);

        assertThrows(CustomException.class, () -> userService.add(newUser));
    }

    @Test
    @DisplayName("Register success encodes password and sets default avatar")
    void add_success() {
        User newUser = new User();
        newUser.setName("newname");
        newUser.setStudentId("new001");
        newUser.setPassword(TEST_PASSWORD);

        when(userDao.findByName("newname")).thenReturn(null);
        when(userDao.findByStudentId("new001")).thenReturn(null);
        when(userDao.insertSelective(any(User.class))).thenReturn(1);

        assertDoesNotThrow(() -> userService.add(newUser));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDao).insertSelective(captor.capture());
        User saved = captor.getValue();
        assertTrue(saved.getPassword().startsWith("$2a$"), "Password should be BCrypt encoded");
        assertNotNull(saved.getAvatar(), "Default avatar should be set");
    }

    @Test
    @DisplayName("Update re-encodes non-BCrypt-started passwords")
    void update_reEncodesPassword() {
        User updateUser = new User();
        updateUser.setId(1);
        updateUser.setPassword("plainPassword123!");

        userService.update(updateUser);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDao).updateByPrimaryKeySelective(captor.capture());
        assertTrue(captor.getValue().getPassword().startsWith("$2a$"));
    }

    @Test
    @DisplayName("Update does not re-encode already-BCrypt passwords")
    void update_doesNotReEncodeBCrypt() {
        User updateUser = new User();
        updateUser.setId(1);
        updateUser.setPassword("$2a$12$abcdefghijklmnopqrstuv");

        userService.update(updateUser);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDao).updateByPrimaryKeySelective(captor.capture());
        assertEquals("$2a$12$abcdefghijklmnopqrstuv", captor.getValue().getPassword());
    }

    @Test
    @DisplayName("findById delegates to DAO")
    void findById() {
        when(userDao.selectByPrimaryKey(1)).thenReturn(testUser);
        User result = userService.findById(1);
        assertEquals(testUser, result);
    }

    @Test
    @DisplayName("delete delegates to DAO")
    void delete() {
        userService.delete(1);
        verify(userDao).deleteByPrimaryKey(1);
    }
}
