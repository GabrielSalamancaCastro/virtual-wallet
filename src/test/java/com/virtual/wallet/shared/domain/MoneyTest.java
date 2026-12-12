package com.virtual.wallet.shared.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

public class MoneyTest {

    @Test
    void shouldRejectNegativeAmount() {
        assertThatThrownBy(() -> Money.of(-1, Currency.COP))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullCurrency() {
        assertThatThrownBy(() -> new Money(100L, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldSumSameCurrency() {
        Money result = Money.of(100, Currency.COP).plus(Money.of(50, Currency.COP));
        assertThat(result.amountMinor()).isEqualTo(150);
    }

    @Test
    void shouldRejectSumOfDifferentCurrencies() {
        assertThatThrownBy(() -> Money.of(100, Currency.COP).plus(Money.of(50, Currency.USD)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch");
    }

    @Test
    void shouldRejectSubtractionThatGoesNegative() {
        assertThatThrownBy(() -> Money.of(50, Currency.COP).minus(Money.of(100, Currency.COP)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
