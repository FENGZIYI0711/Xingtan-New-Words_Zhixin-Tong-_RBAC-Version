package com.example.controller;

import com.example.common.CaptureConfig;
import com.example.common.JwtTokenUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private static final String CAPTCHA_KEY = "test-login-key";

    @BeforeEach
    void setUpCaptcha() {
        CaptureConfig.put(CAPTCHA_KEY, "abcd");
    }

    @AfterEach
    void tearDownCaptcha() {
        CaptureConfig.remove(CAPTCHA_KEY);
    }

    @Test
    @Order(1)
    @DisplayName("Login success with valid credentials and captcha")
    void login_success() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "studentId", "test001",
                "password", "TestPass123!",
                "verCode", "abcd"
        ));

        mockMvc.perform(post("/user/login?key=" + CAPTCHA_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.token").value(notNullValue()))
                .andExpect(jsonPath("$.data.name").value("TestAdmin"));
    }

    @Test
    @DisplayName("Login fails with wrong password")
    void login_wrongPassword() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "studentId", "test001",
                "password", "WrongPassword123!",
                "verCode", "abcd"
        ));

        mockMvc.perform(post("/user/login?key=" + CAPTCHA_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"));
    }

    @Test
    @DisplayName("Login fails with invalid captcha")
    void login_invalidCaptcha() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "studentId", "test001",
                "password", "TestPass123!",
                "verCode", "wrong"
        ));

        mockMvc.perform(post("/user/login?key=" + CAPTCHA_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"))
                .andExpect(jsonPath("$.msg").value("验证码不正确"));
    }

    @Test
    @DisplayName("Login fails with missing captcha")
    void login_missingCaptcha() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "studentId", "test001",
                "password", "TestPass123!"
        ));

        mockMvc.perform(post("/user/login?key=" + CAPTCHA_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"));
    }

    @Test
    @DisplayName("Register new user successfully")
    void register_success() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "name", "NewUser",
                "studentId", "new789",
                "password", "TestPass123!",
                "phone", "13900000000",
                "role", "STUDENT"
        ));

        mockMvc.perform(post("/user/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }

    @Test
    @DisplayName("Register fails with duplicate name")
    void register_duplicateName() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "name", "TestAdmin",
                "studentId", "unique001",
                "password", "TestPass123!"
        ));

        mockMvc.perform(post("/user/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"));
    }
}
