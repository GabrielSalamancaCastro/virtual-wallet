package com.virtualwallet.application.transfer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualwallet.application.outbox.TransferRequestedHandler;
import com.virtualwallet.domain.ledger.LedgerEntry;
import com.virtualwallet.domain.ledger.LedgerRepository;
import com.virtualwallet.domain.outbox.OutboxEvent;
import com.virtualwallet.domain.outbox.OutboxRepository;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.DomainException;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.Transfer;
import com.virtualwallet.domain.transfer.TransferRepository;
import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletNotFoundException;
import com.virtualwallet.domain.wallet.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreateTransferUseCase {

    private final WalletRepository walletRepository;
    private final TransferRepository transferRepository;
    private final LedgerRepository ledgerRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public Transfer execute(UUID senderUserId, Command command) {
        Money amount = Money.of(command.amount(), command.currency());

        Wallet sender = walletRepository.findByUserId(senderUserId)
                .orElseThrow(() -> new WalletNotFoundException(
                        "no wallet found for user " + senderUserId));

        Wallet receiver = walletRepository.findByWalletNumber(command.receiverWalletNumber())
                .orElseThrow(() -> new WalletNotFoundException(
                        "receiver wallet not found: " + command.receiverWalletNumber()));

        if (sender.getId().equals(receiver.getId())) {
            throw new SelfTransferException("cannot transfer to your own wallet");
        }

        if (sender.getCurrency() != receiver.getCurrency()) {
            throw new CurrencyMismatchException(
                    "sender currency " + sender.getCurrency()
                            + " does not match receiver currency " + receiver.getCurrency());
        }

        // Debit sender (validates active status, positive amount, funds)
        sender.debit(amount);
        walletRepository.save(sender);

        // Create transfer in RESERVED
        Transfer transfer = Transfer.reserve(
                sender.getId(),
                receiver.getId(),
                amount,
                command.description());
        Transfer savedTransfer = transferRepository.save(transfer);

        // Append ledger DEBIT entry (audit)
        ledgerRepository.save(LedgerEntry.debit(
                savedTransfer.getId(),
                sender.getId(),
                amount,
                sender.getBalance()));

        writeTransferRequestedEvent(savedTransfer);

        return savedTransfer;
    }

    private void writeTransferRequestedEvent(Transfer transfer) {
        try {
            var payload = objectMapper.writeValueAsString(Map.of(
                    "transferId", transfer.getId().value().toString(),
                    "senderWalletId", transfer.getSenderWalletId().value().toString(),
                    "receiverWalletId", transfer.getReceiverWalletId().value().toString(),
                    "amount", transfer.getAmount().amount().toPlainString(),
                    "currency", transfer.getAmount().currency().name(),
                    "description", transfer.getDescription() == null ? "" : transfer.getDescription(),
                    "requestedAt", Instant.now().toString()));

            OutboxEvent event = OutboxEvent.pending(
                    "transfer",
                    transfer.getId().value(),
                    TransferRequestedHandler.EVENT_TYPE,
                    payload);
            outboxRepository.save(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("failed to serialize TransferRequested payload", ex);
        }
    }

    public record Command(
            String receiverWalletNumber,
            BigDecimal amount,
            Currency currency,
            String description) {
    }

    public static class SelfTransferException extends DomainException {
        public SelfTransferException(String message) {
            super(message);
        }
    }

    public static class CurrencyMismatchException extends DomainException {
        public CurrencyMismatchException(String message) {
            super(message);
        }
    }
}
