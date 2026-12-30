package com.virtualwallet.infrastructure.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualwallet.AbstractPostgresTest;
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

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class TransferControllerIT extends AbstractPostgresTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserJpaRepository userJpaRepository;
    @Autowired WalletJpaRepository walletJpaRepository;
    @Autowired TransferJpaRepository transferJpaRepository;
    @Autowired LedgerEntryJpaRepository ledgerEntryJpaRepository;

    @BeforeEach
    void clean() {
        ledgerEntryJpaRepository.deleteAll();
        transferJpaRepository.deleteAll();
        walletJpaRepository.deleteAll();
        userJpaRepository.deleteAll();
    }

    @Test
    void end_to_end_transfer_debits_sender_and_creates_ledger() throws Exception {
        String senderToken = registerAndGetToken("sender@example.com", "sender-pw", "+573001110001", "SND");
        String receiverToken = registerAndGetToken("receiver@example.com", "receiver-pw", "+573001110002", "RCV");

        var senderWallet = walletJpaRepository.findAll().stream()
                .filter(w -> w.getWalletNumber() != null)
                .filter(w -> w.getBalance().signum() == 0)
                .findFirst()
                .orElseThrow();
        for (var w : walletJpaRepository.findAll()) {
            w.setBalance(new java.math.BigDecimal("100"));
            walletJpaRepository.save(w);
        }

        String receiverWalletNumber = walletJpaRepository.findAll().stream()
                .filter(w -> !w.getId().equals(senderWallet.getId()))
                .findFirst()
                .orElseThrow()
                .getWalletNumber();

        var body = Map.of(
                "receiverWalletNumber", receiverWalletNumber,
                "amount", "30.00",
                "description", "rent");

        mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andExpect(jsonPath("$.amount").value(30.00))
                .andExpect(jsonPath("$.currency").value("COP"));

        assertThat(transferJpaRepository.count()).isEqualTo(1);
        assertThat(ledgerEntryJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void rejects_unauthenticated_request() throws Exception {
        var body = Map.of(
                "receiverWalletNumber", "VW-0000000002",
                "amount", "10.00");

        mockMvc.perform(post("/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejects_insufficient_funds() throws Exception {
        String senderToken = registerAndGetToken("poor@example.com", "poor-pw", "+573001110003", "POOR");
        registerAndGetToken("rich@example.com", "rich-pw", "+573001110004", "RICH");

        String receiverWalletNumber = walletJpaRepository.findAll().stream()
                .filter(w -> !w.getUserId().equals(userIdForEmail("rich@example.com")))
                .findFirst()
                .orElseThrow()
                .getWalletNumber();

        var body = Map.of(
                "receiverWalletNumber", receiverWalletNumber,
                "amount", "10.00");

        mockMvc.perform(post("/v1/transfers")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnprocessableEntity());
    }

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

        JsonNode node = objectMapper.readTree(response);
        return node.get("accessToken").asText();
    }

    private java.util.UUID userIdForEmail(String email) {
        return userJpaRepository.findByEmail(email).orElseThrow().getId();
    }
}
