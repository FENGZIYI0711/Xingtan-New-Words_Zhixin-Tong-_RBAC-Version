package com.example.controller;

import com.example.common.JwtTokenUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityDashboardControllerTest {

    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("GET /securityDashboard/overview returns dashboard stats")
    void overview_withToken() throws Exception {
        String token = JwtTokenUtils.genToken("1");

        mockMvc.perform(get("/securityDashboard/overview")
                        .header("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.fileTotal").value(greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.data.userTotal").value(greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.data.roleTotal").value(greaterThanOrEqualTo(0)));
    }

    @Test
    @DisplayName("GET /securityDashboard/overview without token returns error")
    void overview_withoutToken() throws Exception {
        mockMvc.perform(get("/securityDashboard/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"));
    }
}
