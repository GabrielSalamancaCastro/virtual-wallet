package com.virtualwallet.application.outbox;

import com.virtualwallet.AbstractPostgresTest;
import com.virtualwallet.domain.outbox.OutboxEvent;
import com.virtualwallet.domain.outbox.OutboxRepository;
import com.virtualwallet.domain.outbox.OutboxStatus;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.Transfer;
import com.virtualwallet.domain.transfer.TransferRepository;
import com.virtualwallet.domain.transfer.TransferStatus;
import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletRepository;
import com.virtualwallet.infrastructure.persistence.jpa.OutboxEventJpaRepository;
import com.virtualwallet.infrastructure.persistence.jpa.UserEntity;
import com.virtualwallet.infrastructure.persistence.jpa.UserJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxPublisherIT extends AbstractPostgresTest {

    @Autowired OutboxPublisher publisher;
    @Autowired OutboxRepository outboxRepository;
    @Autowired OutboxEventJpaRepository outboxJpa;
    @Autowired TransferRepository transferRepository;
    @Autowired WalletRepository walletRepository;
    @Autowired UserJpaRepository userJpaRepository;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @BeforeEach
    void clean() {
        outboxJpa.deleteAll();
    }

    @Test
    void publishes_pending_transfer_requested_event_and_marks_transfer_sent() throws Exception {
        UUID userId = createUser();
        Wallet sender = walletRepository.save(Wallet.createNew(userId, "W-" + UUID.randomUUID(), Currency.COP));
        Wallet receiver = walletRepository.save(Wallet.createNew(userId, "W-" + UUID.randomUUID(), Currency.COP));

        Transfer transfer = Transfer.reserve(
                sender.getId(), receiver.getId(),
                Money.of(new BigDecimal("30"), Currency.COP), "rent");
        transfer = transferRepository.save(transfer);

        String payload = objectMapper.writeValueAsString(Map.of(
                "transferId", transfer.getId().value().toString(),
                "senderWalletId", sender.getId().value().toString(),
                "receiverWalletId", receiver.getId().value().toString(),
                "amount", "30.0000",
                "currency", "COP",
                "description", "rent",
                "requestedAt", Instant.now().toString()));

        outboxRepository.save(OutboxEvent.pending(
                "transfer", transfer.getId().value(), "TransferRequested", payload));

        publisher.poll();

        var events = outboxJpa.findAll();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getStatus()).isEqualTo(OutboxStatus.PUBLISHED.name());
        assertThat(events.get(0).getPublishedAt()).isNotNull();

        var reloaded = transferRepository.findById(transfer.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(TransferStatus.SENT_TO_BANK);
        assertThat(reloaded.getBankReference()).startsWith("STUB-");
    }

    @Test
    void empty_outbox_does_nothing() {
        publisher.poll();
        assertThat(outboxJpa.findAll()).isEmpty();
    }

    @Test
    void permanent_failure_on_unknown_event_type() {
        outboxRepository.save(OutboxEvent.pending(
                "test", UUID.randomUUID(), "UnknownEventType", "{}"));

        publisher.poll();

        var events = outboxJpa.findAll();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getStatus()).isEqualTo(OutboxStatus.FAILED.name());
        assertThat(events.get(0).getLastError()).contains("no handler");
    }

    @Test
    void handler_is_idempotent_when_transfer_already_sent() throws Exception {
        UUID userId = createUser();
        Wallet sender = walletRepository.save(Wallet.createNew(userId, "W-" + UUID.randomUUID(), Currency.COP));
        Wallet receiver = walletRepository.save(Wallet.createNew(userId, "W-" + UUID.randomUUID(), Currency.COP));

        Transfer transfer = Transfer.reserve(
                sender.getId(), receiver.getId(),
                Money.of(new BigDecimal("30"), Currency.COP), "rent");
        transfer = transferRepository.save(transfer);

        // Simulate: transfer already SENT_TO_BANK (processed before)
        transfer.markSentToBank("PREVIOUS-REF");
        transferRepository.save(transfer);

        String payload = objectMapper.writeValueAsString(Map.of(
                "transferId", transfer.getId().value().toString(),
                "senderWalletId", sender.getId().value().toString(),
                "receiverWalletId", receiver.getId().value().toString(),
                "amount", "30.0000",
                "currency", "COP",
                "description", "rent",
                "requestedAt", Instant.now().toString()));

        outboxRepository.save(OutboxEvent.pending(
                "transfer", transfer.getId().value(), "TransferRequested", payload));

        publisher.poll();

        // Event is PUBLISHED (handler skipped bank call because transfer already sent)
        var events = outboxJpa.findAll();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getStatus()).isEqualTo(OutboxStatus.PUBLISHED.name());

        // Bank reference is unchanged (PREVIOUS-REF, not a new STUB- ref)
        var reloaded = transferRepository.findById(transfer.getId()).orElseThrow();
        assertThat(reloaded.getBankReference()).isEqualTo("PREVIOUS-REF");
    }

    private UUID createUser() {
        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .email("user-" + UUID.randomUUID() + "@test.com")
                .phone("+57" + (1000000000L + (long) (Math.random() * 899999999L)))
                .fullName("Test")
                .documentType("CC")
                .documentNumber("DOC-" + UUID.randomUUID())
                .passwordHash("$2a$10$dummy")
                .status("ACTIVE")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return userJpaRepository.save(user).getId();
    }
}