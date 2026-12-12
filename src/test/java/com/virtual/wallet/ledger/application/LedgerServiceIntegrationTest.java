package com.virtual.wallet.ledger.application;

import com.virtual.wallet.ledger.domain.model.Account;
import com.virtual.wallet.ledger.domain.model.Transaction;
import com.virtual.wallet.ledger.domain.port.outbound.AccountRepository;
import com.virtual.wallet.ledger.infrastructure.persistence.TransactionJpaRepository;
import com.virtual.wallet.ledger.infrastructure.persistence.LedgerEntryJpaRepository;
import com.virtual.wallet.shared.domain.Currency;
import com.virtual.wallet.shared.domain.Money;
import com.virtual.wallet.shared.domain.exception.AccountNotFoundException;
import com.virtual.wallet.shared.domain.exception.InsufficientFundsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LedgerServiceIntegrationTest {

    @Autowired LedgerService ledgerService;
    @Autowired AccountRepository accountRepository;
    @Autowired TransactionJpaRepository txJpa;
    @Autowired LedgerEntryJpaRepository entryJpa;

    Long accountAId;
    Long accountBId;

    @BeforeEach
    void setUp() {
        Account a = Account.create(1L, "PSP-A", Currency.COP);
        a.credit(Money.of(100_000, Currency.COP));
        accountAId = accountRepository.save(a).getId();

        Account b = Account.create(2L, "PSP-B", Currency.COP);
        accountBId = accountRepository.save(b).getId();
    }

    @Test
    void shouldTransferAndUpdateBalances() {
        Transaction tx = ledgerService.postTransfer(new PostTransferCommand(
                "idem-100", accountAId, accountBId, Money.of(30_000, Currency.COP)));

        assertThat(tx.getStatus()).isEqualTo(Transaction.Status.COMMITTED);
        assertThat(tx.getEntries()).hasSize(2);
        assertThat(entryJpa.findByTransactionId(tx.getId())).hasSize(2);

        assertThat(accountRepository.findById(accountAId).orElseThrow()
                .getBalance().amountMinor()).isEqualTo(70_000);
        assertThat(accountRepository.findById(accountBId).orElseThrow()
                .getBalance().amountMinor()).isEqualTo(30_000);

        assertThat(ledgerService.verifyBalance(accountAId)).isTrue();
        assertThat(ledgerService.verifyBalance(accountBId)).isTrue();
    }

    @Test
    void shouldBeIdempotent() {
        var cmd = new PostTransferCommand("idem-200", accountAId, accountBId,
                Money.of(10_000, Currency.COP));

        Transaction first = ledgerService.postTransfer(cmd);
        Transaction second = ledgerService.postTransfer(cmd);

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(accountRepository.findById(accountAId).orElseThrow()
                .getBalance().amountMinor()).isEqualTo(90_000);
        assertThat(accountRepository.findById(accountBId).orElseThrow()
                .getBalance().amountMinor()).isEqualTo(10_000);
    }

    @Test
    void shouldFailWhenInsufficientFunds() {
        assertThatThrownBy(() -> ledgerService.postTransfer(
                new PostTransferCommand("idem-300", accountAId, accountBId,
                        Money.of(500_000, Currency.COP))))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(accountRepository.findById(accountAId).orElseThrow()
                .getBalance().amountMinor()).isEqualTo(100_000);
        assertThat(txJpa.findByIdempotencyKey("idem-300")).isEmpty();
    }

    @Test
    void shouldFailWhenAccountDoesNotExist() {
        assertThatThrownBy(() -> ledgerService.postTransfer(
                new PostTransferCommand("idem-400", accountAId, 999L,
                        Money.of(1_000, Currency.COP))))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void shouldRejectCurrencyMismatch() {
        assertThatThrownBy(() -> ledgerService.postTransfer(
                new PostTransferCommand("idem-500", accountAId, accountBId,
                        Money.of(1_000, Currency.USD))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch");
    }
}
