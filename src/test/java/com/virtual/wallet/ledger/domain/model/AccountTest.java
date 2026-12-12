package com.virtual.wallet.ledger.domain.model;

import com.virtual.wallet.shared.domain.Currency;
import com.virtual.wallet.shared.domain.Money;
import com.virtual.wallet.shared.domain.exception.InsufficientFundsException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class AccountTest {

    @Test
    void shouldDebitWhenEnoughBalance() {
        Account acc = Account.restore(1L, 10L, "PSP-A", Currency.COP,
                Money.of(100_000, Currency.COP), 0L,
                java.time.Instant.now(), java.time.Instant.now());

        acc.debit(Money.of(30_000, Currency.COP));

        assertThat(acc.getBalance().amountMinor()).isEqualTo(70_000);
    }

    @Test
    void shouldRejectDebitWhenInsufficientFunds() {
        Account acc = Account.restore(1L, 10L, "PSP-A", Currency.COP,
                Money.of(10_000, Currency.COP), 0L,
                java.time.Instant.now(), java.time.Instant.now());

        assertThatThrownBy(() -> acc.debit(Money.of(20_000, Currency.COP)))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void shouldCreditAlways() {
        Account acc = Account.create(10L, "PSP-A", Currency.COP);
        acc.credit(Money.of(5_000, Currency.COP));
        assertThat(acc.getBalance().amountMinor()).isEqualTo(5_000);
    }
}
