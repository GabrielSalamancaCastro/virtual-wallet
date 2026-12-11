package com.virtual.wallet.shared.domain;
import java.util.Objects;

public record Money(Long amountMinor, Currency currency) {

    public Money {
        Objects.requireNonNull(amountMinor, "amountMinor must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        if (amountMinor < 0) {
            throw new IllegalArgumentException("amountMinor must be >= 0");
        }
    }

    public static Money of(long amountMinor, Currency currency) {
        return new Money(amountMinor, currency);
    }

    public Money plus(Money other) {
        ensureSameCurrency(other);
        return new Money(this.amountMinor + other.amountMinor, this.currency);
    }

    public Money minus(Money other) {
        ensureSameCurrency(other);
        long result = this.amountMinor - other.amountMinor;
        if (result < 0) {
            throw new IllegalArgumentException("Result would be negative");
        }
        return new Money(result, this.currency);
    }

    public boolean isGreaterThan(Money other) {
        ensureSameCurrency(other);
        return this.amountMinor > other.amountMinor;
    }

    public boolean isGreaterOrEqualThan(Money other) {
        ensureSameCurrency(other);
        return this.amountMinor >= other.amountMinor;
    }

    private void ensureSameCurrency(Money other) {
        if (this.currency != other.currency) {
            throw new IllegalArgumentException(
                    "Currency mismatch: " + this.currency + " vs " + other.currency
            );
        }
    }
}
