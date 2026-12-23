package com.virtualwallet.domain.wallet;

import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletTest {

    private Wallet newWallet() {
        return Wallet.createNew(java.util.UUID.randomUUID(), "W-001", Currency.COP);
    }
    @Test
    void new_wallet_starts_at_zero_and_active() {
        Wallet w = newWallet();
        assertThat(w.getBalance()).isEqualTo(Money.zero(Currency.COP));
        assertThat(w.getStatus()).isEqualTo(WalletStatus.ACTIVE);
        assertThat(w.getVersion()).isZero();
    }

    @Test
    void credit_increases_balance_and_version() {
        Wallet w = newWallet();
        w.credit(Money.of(new BigDecimal("100"), Currency.COP));
        assertThat(w.getBalance()).isEqualTo(Money.of(new BigDecimal("100"), Currency.COP));
        assertThat(w.getVersion()).isEqualTo(1);
    }

    @Test
    void debit_decreases_balance_and_version() {
        Wallet w = newWallet();
        w.credit(Money.of(new BigDecimal("100"), Currency.COP));
        w.debit(Money.of(new BigDecimal("30"), Currency.COP));
        assertThat(w.getBalance()).isEqualTo(Money.of(new BigDecimal("70"), Currency.COP));
        assertThat(w.getVersion()).isEqualTo(2);
    }

    @Test
    void debit_beyond_balance_does_not_mutate_wallet() {
        Wallet w = newWallet();
        w.credit(Money.of(new BigDecimal("10"), Currency.COP));
        long versionBefore = w.getVersion();

        assertThatThrownBy(() -> w.debit(Money.of(new BigDecimal("11"), Currency.COP)))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(w.getBalance()).isEqualTo(Money.of(new BigDecimal("10"), Currency.COP));
        assertThat(w.getVersion()).isEqualTo(versionBefore);
    }

    @Test
    void debit_of_exact_balance_succeeds() {
        Wallet w = newWallet();
        w.credit(Money.of(new BigDecimal("10"), Currency.COP));
        w.debit(Money.of(new BigDecimal("10"), Currency.COP));
        assertThat(w.getBalance()).isEqualTo(Money.zero(Currency.COP));
    }

    @Test
    void rejects_zero_or_negative_amounts() {
        Wallet w = newWallet();
        assertThatThrownBy(() -> w.credit(Money.zero(Currency.COP)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejects_currency_mismatch() {
        Wallet w = newWallet();
        assertThatThrownBy(() -> w.credit(Money.of(BigDecimal.ONE, Currency.USD)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("currency");
    }

    @Test
    void suspended_wallet_rejects_credit_and_debit() {
        Wallet w = newWallet();
        w.suspend();
        assertThatThrownBy(() -> w.credit(Money.of(BigDecimal.ONE, Currency.COP)))
                .isInstanceOf(WalletNotActiveException.class);
    }

    @Test
    void cannot_close_wallet_with_non_zero_balance() {
        Wallet w = newWallet();
        w.credit(Money.of(new BigDecimal("5"), Currency.COP));
        assertThatThrownBy(w::close)
                .isInstanceOf(WalletNotEmptyException.class)
                .hasMessageContaining("non-zero");
    }

    @Test
    void can_close_empty_wallet() {
        Wallet w = newWallet();
        w.close();
        assertThat(w.getStatus()).isEqualTo(WalletStatus.CLOSED);
    }

    @Test
    void cannot_suspend_closed_wallet() {
        Wallet w = newWallet();
        w.close();
        assertThatThrownBy(w::suspend)
                .isInstanceOf(WalletClosedException.class);
    }
}
