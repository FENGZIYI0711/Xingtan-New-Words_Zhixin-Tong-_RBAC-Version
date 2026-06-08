package com.example.controller;

import com.example.common.JwtTokenUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditChainControllerTest {

    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("GET /auditChain/verify as super admin returns chain status")
    void verify_asSuperAdmin() throws Exception {
        String token = JwtTokenUtils.genToken("1");

        mockMvc.perform(get("/auditChain/verify")
                        .header("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }

    @Test
    @DisplayName("GET /auditChain/verify without token returns error")
    void verify_unauthenticated() throws Exception {
        mockMvc.perform(get("/auditChain/verify"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"));
    }
}
