package com.virtualwallet.infrastructure.web;

import com.virtualwallet.application.transfer.CreateTransferUseCase;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.transfer.Transfer;
import com.virtualwallet.infrastructure.security.AuthenticatedUser;
import com.virtualwallet.infrastructure.web.dto.CreateTransferRequest;
import com.virtualwallet.infrastructure.web.dto.TransferResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final CreateTransferUseCase createTransferUseCase;

    @PostMapping
    public ResponseEntity<TransferResponse> create(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateTransferRequest request) {

        Transfer transfer = createTransferUseCase.execute(
                authenticatedUser.userId().value(),
                new CreateTransferUseCase.Command(
                        request.receiverWalletNumber(),
                        request.amount(),
                        Currency.COP,
                        request.description()));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TransferResponse.from(transfer));
    }
}
