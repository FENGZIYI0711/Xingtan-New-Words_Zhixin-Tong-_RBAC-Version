package com.example.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ShareControllerTest {

    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("GET /share/{token}/info returns share info for valid token")
    void info_validToken() throws Exception {
        mockMvc.perform(get("/share/test-share-token-001/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }

    @Test
    @DisplayName("GET /share/{token}/info returns error for invalid token")
    void info_invalidToken() throws Exception {
        mockMvc.perform(get("/share/nonexistent-token-xyz/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"));
    }

    @Test
    @DisplayName("GET /share/{token}/download with correct access code succeeds")
    void download_withCorrectAccessCode() throws Exception {
        mockMvc.perform(get("/share/test-share-token-001/download")
                        .param("code", "1234"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("test-file.txt")))
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string("shared test file\n"));
    }

    @Test
    @DisplayName("GET /share/{token}/download with wrong access code fails")
    void download_wrongAccessCode() throws Exception {
        mockMvc.perform(get("/share/test-share-token-001/download")
                        .param("code", "0000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"))
                .andExpect(jsonPath("$.msg").value("提取码错误"));
    }

    @Test
    @DisplayName("GET /share/{token}/download for expired share fails")
    void download_expiredLink() throws Exception {
        mockMvc.perform(get("/share/expired-share-token/download"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"))
                .andExpect(jsonPath("$.msg").value("分享链接已过期"));
    }

    @Test
    @DisplayName("GET /share/{token}/download for disabled share fails")
    void download_disabledLink() throws Exception {
        mockMvc.perform(get("/share/disabled-share-token/download"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"))
                .andExpect(jsonPath("$.msg").value("分享链接已停用"));
    }

    @Test
    @DisplayName("GET /share/{token}/download for exhausted limit fails")
    void download_limitExceeded() throws Exception {
        mockMvc.perform(get("/share/limit-share-token/download"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"))
                .andExpect(jsonPath("$.msg").value("分享链接已达到最大下载次数"));
    }
}
