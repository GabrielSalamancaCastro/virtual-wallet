package com.virtualwallet.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualwallet.AbstractPostgresTest;
import com.virtualwallet.infrastructure.persistence.jpa.UserJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AuthControllerIT extends AbstractPostgresTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userJpaRepository;

    @BeforeEach
    void clean() {
        userJpaRepository.deleteAll();
    }

    @Test
    void register_then_login_returns_tokens() throws Exception {
        var registerBody = Map.of(
                "email", "alice@example.com",
                "password", "supersecret123",
                "phone", "+573001112233",
                "fullName", "Alice",
                "documentType", "CC",
                "documentNumber", "123456");

        mockMvc.perform(post("/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));

        var loginBody = Map.of(
                "email", "alice@example.com",
                "password", "supersecret123");

        mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void register_duplicate_email_returns_conflict() throws Exception {
        var body = Map.of(
                "email", "bob@example.com",
                "password", "supersecret123",
                "phone", "+573001112233",
                "fullName", "Bob",
                "documentType", "CC",
                "documentNumber", "123456");

        mockMvc.perform(post("/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict());
    }

    @Test
    void login_with_wrong_password_returns_unauthorized() throws Exception {
        var registerBody = Map.of(
                "email", "carol@example.com",
                "password", "supersecret123",
                "phone", "+573001112233",
                "fullName", "Carol",
                "documentType", "CC",
                "documentNumber", "123456");

        mockMvc.perform(post("/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated());

        var loginBody = Map.of(
                "email", "carol@example.com",
                "password", "wrong-password");

        mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginBody)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protected_endpoint_without_token_returns_unauthorized() throws Exception {
        // /v1/transfers doesn't exist yet (Fase 3b), but Spring Security
        // rejects unauthenticated requests before routing, so any path outside
        // /v1/auth/** and /actuator/health should return 401.
        mockMvc.perform(post("/v1/anything"))
                .andExpect(status().isUnauthorized());
    }
}
