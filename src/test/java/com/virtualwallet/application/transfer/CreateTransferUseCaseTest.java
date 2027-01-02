package com.virtualwallet.application.transfer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualwallet.domain.ledger.LedgerEntry;
import com.virtualwallet.domain.ledger.LedgerRepository;
import com.virtualwallet.domain.outbox.OutboxEvent;
import com.virtualwallet.domain.outbox.OutboxRepository;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.Transfer;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.domain.transfer.TransferRepository;
import com.virtualwallet.domain.transfer.TransferStatus;
import com.virtualwallet.domain.wallet.InsufficientFundsException;
import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletId;
import com.virtualwallet.domain.wallet.WalletNotFoundException;
import com.virtualwallet.domain.wallet.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateTransferUseCaseTest {

    private InMemoryWalletRepository walletRepository;
    private InMemoryTransferRepository transferRepository;
    private InMemoryLedgerRepository ledgerRepository;
    private InMemoryOutboxRepository outboxRepository;
    private CreateTransferUseCase useCase;

    private UUID senderUserId;
    private Wallet sender;
    private Wallet receiver;

    @BeforeEach
    void setUp() {
        walletRepository = new InMemoryWalletRepository();
        transferRepository = new InMemoryTransferRepository();
        ledgerRepository = new InMemoryLedgerRepository();
        outboxRepository = new InMemoryOutboxRepository();
        useCase = new CreateTransferUseCase(
                walletRepository, transferRepository, ledgerRepository,
                outboxRepository, new ObjectMapper());

        senderUserId = UUID.randomUUID();
        sender = Wallet.createNew(senderUserId, "VW-0000000001", Currency.COP);
        sender.credit(Money.of(new BigDecimal("100"), Currency.COP));
        receiver = Wallet.createNew(UUID.randomUUID(), "VW-0000000002", Currency.COP);
        walletRepository.save(sender);
        walletRepository.save(receiver);
    }

    @Test
    void creates_transfer_and_debits_sender() {
        Transfer transfer = useCase.execute(senderUserId, new CreateTransferUseCase.Command(
                receiver.getWalletNumber(),
                new BigDecimal("30"),
                Currency.COP,
                "rent"));

        assertThat(transfer.getStatus()).isEqualTo(TransferStatus.RESERVED);
        assertThat(transfer.getAmount()).isEqualTo(Money.of(new BigDecimal("30"), Currency.COP));
        assertThat(transfer.getSenderWalletId()).isEqualTo(sender.getId());
        assertThat(transfer.getReceiverWalletId()).isEqualTo(receiver.getId());

        Wallet reloadedSender = walletRepository.findById(sender.getId()).orElseThrow();
        assertThat(reloadedSender.getBalance()).isEqualTo(Money.of(new BigDecimal("70"), Currency.COP));

        List<LedgerEntry> entries = ledgerRepository.findByTransferId(transfer.getId());
        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getEntryType()).isEqualTo(LedgerEntry.EntryType.DEBIT);
        assertThat(entries.get(0).getAmount()).isEqualTo(Money.of(new BigDecimal("30"), Currency.COP));
        assertThat(entries.get(0).getBalanceAfter()).isEqualTo(Money.of(new BigDecimal("70"), Currency.COP));
    }

    @Test
    void rejects_insufficient_funds() {
        assertThatThrownBy(() -> useCase.execute(senderUserId, new CreateTransferUseCase.Command(
                receiver.getWalletNumber(),
                new BigDecimal("200"),
                Currency.COP,
                "too much")))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void rejects_unknown_receiver() {
        assertThatThrownBy(() -> useCase.execute(senderUserId, new CreateTransferUseCase.Command(
                "VW-9999999999",
                new BigDecimal("10"),
                Currency.COP,
                "nope")))
                .isInstanceOf(WalletNotFoundException.class);
    }

    @Test
    void rejects_unknown_sender_user() {
        assertThatThrownBy(() -> useCase.execute(UUID.randomUUID(), new CreateTransferUseCase.Command(
                receiver.getWalletNumber(),
                new BigDecimal("10"),
                Currency.COP,
                "nope")))
                .isInstanceOf(WalletNotFoundException.class);
    }

    @Test
    void rejects_self_transfer() {
        assertThatThrownBy(() -> useCase.execute(senderUserId, new CreateTransferUseCase.Command(
                sender.getWalletNumber(),
                new BigDecimal("10"),
                Currency.COP,
                "self")))
                .isInstanceOf(CreateTransferUseCase.SelfTransferException.class);
    }

    @Test
    void does_not_mutate_on_failure() {
        Money balanceBefore = sender.getBalance();
        long versionBefore = sender.getVersion();

        assertThatThrownBy(() -> useCase.execute(senderUserId, new CreateTransferUseCase.Command(
                receiver.getWalletNumber(),
                new BigDecimal("200"),
                Currency.COP,
                "too much")))
                .isInstanceOf(InsufficientFundsException.class);

        Wallet reloaded = walletRepository.findById(sender.getId()).orElseThrow();
        assertThat(reloaded.getBalance()).isEqualTo(balanceBefore);
        assertThat(reloaded.getVersion()).isEqualTo(versionBefore);
        assertThat(ledgerRepository.findByTransferId(TransferId.newId())).isEmpty();
    }

    @Test
    void writes_transfer_requested_outbox_event_in_same_flow() {
        Transfer transfer = useCase.execute(senderUserId, new CreateTransferUseCase.Command(
                receiver.getWalletNumber(),
                new BigDecimal("30"),
                Currency.COP,
                "rent"));

        assertThat(outboxRepository.events).hasSize(1);
        assertThat(outboxRepository.events.get(0).getEventType()).isEqualTo("TransferRequested");
        assertThat(outboxRepository.events.get(0).getAggregateId()).isEqualTo(transfer.getId().value());
        assertThat(outboxRepository.events.get(0).getPayload()).contains(transfer.getId().value().toString());
    }

    // --- fakes ---

    static class InMemoryWalletRepository implements WalletRepository {
        private final Map<WalletId, Wallet> byId = new HashMap<>();

        @Override public Wallet save(Wallet w) { byId.put(w.getId(), w); return w; }
        @Override public Optional<Wallet> findById(WalletId id) { return Optional.ofNullable(byId.get(id)); }
        @Override public Optional<Wallet> findByWalletNumber(String number) {
            return byId.values().stream().filter(w -> w.getWalletNumber().equals(number)).findFirst();
        }
        @Override public Optional<Wallet> findByUserId(UUID userId) {
            return byId.values().stream().filter(w -> w.getUserId().equals(userId)).findFirst();
        }
    }

    static class InMemoryTransferRepository implements TransferRepository {
        private final Map<TransferId, Transfer> byId = new HashMap<>();

        @Override public Transfer save(Transfer t) { byId.put(t.getId(), t); return t; }
        @Override public Optional<Transfer> findById(TransferId id) { return Optional.ofNullable(byId.get(id)); }
    }

    static class InMemoryLedgerRepository implements LedgerRepository {
        private final List<LedgerEntry> entries = new ArrayList<>();

        @Override public LedgerEntry save(LedgerEntry e) { entries.add(e); return e; }
        @Override public List<LedgerEntry> findByTransferId(TransferId transferId) {
            return entries.stream().filter(e -> e.getTransferId().equals(transferId)).toList();
        }
    }

    static class InMemoryOutboxRepository implements OutboxRepository {
        private final List<OutboxEvent> events = new ArrayList<>();
        private long seq = 1;

        @Override public OutboxEvent save(OutboxEvent e) {
            var saved = OutboxEvent.builder()
                    .id(seq++)
                    .aggregateType(e.getAggregateType())
                    .aggregateId(e.getAggregateId())
                    .eventType(e.getEventType())
                    .payload(e.getPayload())
                    .status(e.getStatus())
                    .retryCount(e.getRetryCount())
                    .nextRetryAt(e.getNextRetryAt())
                    .lastError(e.getLastError())
                    .createdAt(e.getCreatedAt())
                    .publishedAt(e.getPublishedAt())
                    .build();
            events.add(saved);
            return saved;
        }
        @Override public List<OutboxEvent> lockNextBatch(int batchSize) { return List.of(); }
        @Override public void markPublished(Long id) {}
        @Override public void markForRetry(Long id, String error, Instant nextRetryAt) {}
        @Override public void markPermanentFailure(Long id, String error) {}
    }
}