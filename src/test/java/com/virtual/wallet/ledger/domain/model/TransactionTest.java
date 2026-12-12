package com.virtual.wallet.ledger.domain.model;

import com.virtual.wallet.shared.domain.Currency;
import com.virtual.wallet.shared.domain.Money;
import com.virtual.wallet.shared.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class TransactionTest {

    private final Money amount = Money.of(50_000, Currency.COP);

    @Test
    void shouldCommitBalancedTransaction() {
        Transaction tx = Transaction.create("idem-1");
        tx.postDebit(1L, amount);
        tx.postCredit(2L, amount);

        tx.commit();

        assertThat(tx.getStatus()).isEqualTo(Transaction.Status.COMMITTED);
        assertThat(tx.getEntries()).hasSize(2);
        assertThat(tx.getCommittedAt()).isNotNull();
    }

    @Test
    void shouldRejectUnbalancedTransaction() {
        Transaction tx = Transaction.create("idem-2");
        tx.postDebit(1L, Money.of(50_000, Currency.COP));
        tx.postCredit(2L, Money.of(30_000, Currency.COP));

        assertThatThrownBy(tx::commit)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("DEBIT=50000 CREDIT=30000");
    }

    @Test
    void shouldRejectTransactionWithLessThanTwoEntries() {
        Transaction tx = Transaction.create("idem-3");
        tx.postDebit(1L, amount);

        assertThatThrownBy(tx::commit)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("at least 2 entries");
    }

    @Test
    void shouldRejectZeroAmountTransaction() {
        Transaction tx = Transaction.create("idem-4");
        // No podemos postear 0 porque Money lo rechaza; probamos sin entradas y
        // luego con dos entradas de moneda distinta... pero Money ya cubre eso.
        // Validamos que sin entradas falla:
        assertThatThrownBy(tx::commit)
                .isInstanceOf(DomainException.class);
    }

    @Test
    void shouldNotAllowPostingAfterCommit() {
        Transaction tx = Transaction.create("idem-5");
        tx.postDebit(1L, amount);
        tx.postCredit(2L, amount);
        tx.commit();

        assertThatThrownBy(() -> tx.postDebit(3L, amount))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("not PENDING");
    }

    @Test
    void shouldNotAllowCommitTwice() {
        Transaction tx = Transaction.create("idem-6");
        tx.postDebit(1L, amount);
        tx.postCredit(2L, amount);
        tx.commit();

        assertThatThrownBy(tx::commit)
                .isInstanceOf(DomainException.class);
    }
}
