package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RbacControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String adminToken;

    @BeforeEach
    void setUp() {
        adminToken = JwtTokenUtils.genToken("1"); // test admin user id=1
    }

    @Test
    @DisplayName("GET /rbac/me returns current user roles and permissions")
    void me_authenticated() throws Exception {
        mockMvc.perform(get("/rbac/me")
                        .header("token", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.roles").isArray())
                .andExpect(jsonPath("$.data.permissions").isArray());
    }

    @Test
    @DisplayName("GET /rbac/me without token returns error")
    void me_unauthenticated() throws Exception {
        mockMvc.perform(get("/rbac/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("-1"));
    }

    @Test
    @DisplayName("GET /rbac/roles with admin token returns all roles")
    void roles_withToken() throws Exception {
        mockMvc.perform(get("/rbac/roles")
                        .header("token", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(7))));
    }

    @Test
    @DisplayName("GET /rbac/permissions with admin token returns all permissions")
    void permissions_withToken() throws Exception {
        mockMvc.perform(get("/rbac/permissions")
                        .header("token", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(9))));
    }

    @Test
    @DisplayName("POST /rbac/roles creates new role")
    void saveRole_success() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "code", "TEST_ROLE",
                "name", "Test Role",
                "description", "A role for testing",
                "enabled", true
        ));

        mockMvc.perform(post("/rbac/roles")
                        .header("token", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }

    @Test
    @DisplayName("GET /rbac/roles/{id}/permissions returns permission IDs")
    void getRolePermissions() throws Exception {
        mockMvc.perform(get("/rbac/roles/1/permissions")
                        .header("token", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }

    @Test
    @DisplayName("PUT /rbac/roles/{id}/permissions updates permissions")
    void updateRolePermissions() throws Exception {
        List<Integer> permissionIds = List.of(1, 2, 3);
        String body = objectMapper.writeValueAsString(permissionIds);

        mockMvc.perform(put("/rbac/roles/7/permissions")
                        .header("token", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }

    @Test
    @DisplayName("PUT /rbac/users/{userId}/roles updates user roles")
    void updateUserRoles() throws Exception {
        List<Integer> roleIds = List.of(1);
        String body = objectMapper.writeValueAsString(roleIds);

        mockMvc.perform(put("/rbac/users/2/roles")
                        .header("token", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }
}
