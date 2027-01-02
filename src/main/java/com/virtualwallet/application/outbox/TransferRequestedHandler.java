package com.virtualwallet.application.outbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualwallet.domain.bank.BankGateway;
import com.virtualwallet.domain.outbox.OutboxEvent;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.domain.transfer.TransferRepository;
import com.virtualwallet.domain.transfer.TransferStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransferRequestedHandler implements OutboxEventHandler {

    public static final String EVENT_TYPE = "TransferRequested";

    private final BankGateway bankGateway;
    private final TransferRepository transferRepository;
    private final ObjectMapper objectMapper;

    @Override
    public String supportedEventType() {
        return EVENT_TYPE;
    }

    @Override
    public void handle(OutboxEvent event) {
        try {
            JsonNode payload = objectMapper.readTree(event.getPayload());
            UUID transferId = UUID.fromString(payload.get("transferId").asText());
            BigDecimal amount = new BigDecimal(payload.get("amount").asText());
            String currency = payload.get("currency").asText();
            String receiverReference = payload.get("receiverWalletId").asText();

            BankGateway.BankSubmissionResult result = bankGateway.submitTransfer(
                    TransferId.of(transferId),
                    Money.of(amount, Currency.valueOf(currency)),
                    receiverReference);

            var transferOpt = transferRepository.findById(TransferId.of(transferId));
            if (transferOpt.isEmpty()) {
                throw new RuntimeException("transfer not found: " + transferId);
            }
            var transfer = transferOpt.get();
            if (transfer.getStatus() != TransferStatus.RESERVED) {
                log.warn("transfer {} is in status {}, skipping bank submission",
                        transferId, transfer.getStatus());
                return; // idempotent: already processed
            }

            transfer.markSentToBank(result.bankReference());
            transferRepository.save(transfer);

            log.info("TransferRequested handled: transfer {} sent to bank with ref {}",
                    transferId, result.bankReference());
        } catch (Exception ex) {
            throw new RuntimeException("Failed to handle TransferRequested: " + ex.getMessage(), ex);
        }
    }
}