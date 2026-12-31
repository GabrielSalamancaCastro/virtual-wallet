package com.virtualwallet.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualwallet.AbstractPostgresTest;
import com.virtualwallet.infrastructure.persistence.jpa.IdempotencyKeyJpaRepository;
import com.virtualwallet.infrastructure.persistence.jpa.LedgerEntryJpaRepository;
import com.virtualwallet.infrastructure.persistence.jpa.TransferJpaRepository;
import com.virtualwallet.infrastructure.persistence.jpa.UserJpaRepository;
import com.virtualwallet.infrastructure.persistence.jpa.WalletJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class IdempotencyFilterIT extends AbstractPostgresTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userJpaRepository;
    @Autowired WalletJpaRepository walletJpaRepository;
    @Autowired TransferJpaRepository transferJpaRepository;
    @Autowired LedgerEntryJpaRepository ledgerEntryJpaRepository;
    @Autowired IdempotencyKeyJpaRepository idempotencyKeyJpaRepository;

    @BeforeEach
    void clean() {
        ledgerEntryJpaRepository.deleteAll();
        transferJpaRepository.deleteAll();
        idempotencyKeyJpaRepository.deleteAll();
        walletJpaRepository.deleteAll();
        userJpaRepository.deleteAll();
    }

    @Test
    void missing_idempotency_key_returns_400() throws Exception {
        String token = registerAndGetToken("a@example.com", "pw12345678", "+573001110001", "A");
        registerAndGetToken("b@example.com", "pw12345678", "+573001110002", "B");
        creditWalletForEmail("a@example.com", "100");
        String receiverWallet = walletJpaRepository.findByUserId(userIdForEmail("b@example.com"))
                .orElseThrow().getWalletNumber();

        var body = Map.of("receiverWalletNumber", receiverWallet, "amount", "10.00");

        mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void same_key_same_payload_returns_cached_response() throws Exception {
        String token = registerAndGetToken("a@example.com", "pw12345678", "+573001110001", "A");
        registerAndGetToken("b@example.com", "pw12345678", "+573001110002", "B");
        creditWalletForEmail("a@example.com", "100");
        String receiverWallet = walletJpaRepository.findByUserId(userIdForEmail("b@example.com"))
                .orElseThrow().getWalletNumber();

        var body = Map.of("receiverWalletNumber", receiverWallet, "amount", "10.00");
        String key = UUID.randomUUID().toString();

        String firstResponse = mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String secondResponse = mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertThat(secondResponse).isEqualTo(firstResponse);
        assertThat(transferJpaRepository.count()).isEqualTo(1);
        assertThat(ledgerEntryJpaRepository.count()).isEqualTo(1);
        assertThat(idempotencyKeyJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void same_key_different_payload_returns_422() throws Exception {
        String token = registerAndGetToken("a@example.com", "pw12345678", "+573001110001", "A");
        registerAndGetToken("b@example.com", "pw12345678", "+573001110002", "B");
        creditWalletForEmail("a@example.com", "100");
        String receiverWallet = walletJpaRepository.findByUserId(userIdForEmail("b@example.com"))
                .orElseThrow().getWalletNumber();

        String key = UUID.randomUUID().toString();

        mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverWalletNumber", receiverWallet, "amount", "10.00"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverWalletNumber", receiverWallet, "amount", "20.00"))))
                .andExpect(status().isUnprocessableEntity());

        assertThat(transferJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void same_key_same_amount_different_format_is_idempotent() throws Exception {
        String token = registerAndGetToken("a@example.com", "pw12345678", "+573001110001", "A");
        registerAndGetToken("b@example.com", "pw12345678", "+573001110002", "B");
        creditWalletForEmail("a@example.com", "100");
        String receiverWallet = walletJpaRepository.findByUserId(userIdForEmail("b@example.com"))
                .orElseThrow().getWalletNumber();

        String key = UUID.randomUUID().toString();

        mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverWalletNumber", receiverWallet, "amount", "10"))))
                .andExpect(status().isCreated());

        // "10.00" normalizes to the same hash as "10"
        mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverWalletNumber", receiverWallet, "amount", "10.00"))))
                .andExpect(status().isCreated());

        assertThat(transferJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void idempotency_does_not_apply_to_auth() throws Exception {
        // POST /v1/auth/register without Idempotency-Key must still work
        var body = Map.of(
                "email", "no-idem@example.com",
                "password", "pw12345678",
                "phone", "+573001110099",
                "fullName", "No Idem",
                "documentType", "CC",
                "documentNumber", "999");

        mockMvc.perform(post("/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
    }

    // --- helpers ---

    private String registerAndGetToken(String email, String password, String phone, String doc) throws Exception {
        var body = Map.of(
                "email", email,
                "password", password,
                "phone", phone,
                "fullName", "Test",
                "documentType", "CC",
                "documentNumber", doc);
        String response = mockMvc.perform(post("/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private UUID userIdForEmail(String email) {
        return userJpaRepository.findByEmail(email).orElseThrow().getId();
    }

    private void creditWalletForEmail(String email, String amount) {
        var w = walletJpaRepository.findByUserId(userIdForEmail(email)).orElseThrow();
        w.setBalance(new BigDecimal(amount));
        walletJpaRepository.save(w);
    }
}
