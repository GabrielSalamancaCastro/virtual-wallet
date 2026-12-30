package com.virtualwallet.infrastructure.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateTransferRequest(
        @NotBlank String receiverWalletNumber,
        @NotNull @DecimalMin(value = "0.0001", inclusive = true) BigDecimal amount,
        String description) {
}
