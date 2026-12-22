package com.virtualwallet.domain.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void creates_money_with_normalized_scale() {
        Money m = Money.of(new BigDecimal("10"), Currency.COP);
        assertThat(m.amount()).isEqualByComparingTo("10.0000");
        assertThat(m.currency()).isEqualTo(Currency.COP);
    }

    @Test
    void rejects_null_amount() {
        assertThatThrownBy(() -> new Money(null, Currency.COP))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejects_scale_above_four() {
        assertThatThrownBy(() -> new Money(new BigDecimal("1.23456"), Currency.COP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("scale");
    }

    @Test
    void adds_same_currency() {
        Money a = Money.of(new BigDecimal("10.5"), Currency.COP);
        Money b = Money.of(new BigDecimal("4.5"), Currency.COP);
        assertThat(a.add(b)).isEqualTo(Money.of(new BigDecimal("15"), Currency.COP));
    }

    @Test
    void rejects_add_with_different_currency() {
        Money cop = Money.of(BigDecimal.TEN, Currency.COP);
        Money usd = Money.of(BigDecimal.ONE, Currency.USD);
        assertThatThrownBy(() -> cop.add(usd))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("currency mismatch");
    }

    @Test
    void subtracts_when_result_is_non_negative() {
        Money a = Money.of(new BigDecimal("10"), Currency.COP);
        Money b = Money.of(new BigDecimal("3"), Currency.COP);
        assertThat(a.subtract(b)).isEqualTo(Money.of(new BigDecimal("7"), Currency.COP));
    }

    @Test
    void rejects_subtract_that_would_go_negative() {
        Money a = Money.of(new BigDecimal("3"), Currency.COP);
        Money b = Money.of(new BigDecimal("10"), Currency.COP);
        assertThatThrownBy(() -> a.subtract(b))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("negative");
    }

    @Test
    void zero_is_zero_and_not_positive() {
        Money zero = Money.zero(Currency.COP);
        assertThat(zero.isZero()).isTrue();
        assertThat(zero.isPositive()).isFalse();
    }

    @Test
    void compares_same_currency() {
        Money a = Money.of(new BigDecimal("10"), Currency.COP);
        Money b = Money.of(new BigDecimal("5"), Currency.COP);
        assertThat(a.isGreaterThan(b)).isTrue();
        assertThat(b.isGreaterThan(a)).isFalse();
        assertThat(a.isGreaterThan(a)).isFalse();
    }
}