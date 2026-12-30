package com.virtualwallet.infrastructure.web.dto;

import com.virtualwallet.domain.transfer.Transfer;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferResponse(
        UUID id,
        UUID senderWalletId,
        UUID receiverWalletId,
        BigDecimal amount,
        String currency,
        String description,
        String status,
        String bankReference,
        String failureReason) {

    public static TransferResponse from(Transfer transfer) {
        return new TransferResponse(
                transfer.getId().value(),
                transfer.getSenderWalletId().value(),
                transfer.getReceiverWalletId().value(),
                transfer.getAmount().amount(),
                transfer.getAmount().currency().name(),
                transfer.getDescription(),
                transfer.getStatus().name(),
                transfer.getBankReference(),
                transfer.getFailureReason());
    }
}
