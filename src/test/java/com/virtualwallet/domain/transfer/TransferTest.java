package com.virtualwallet.domain.transfer;

import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.wallet.WalletId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransferTest {

    private final WalletId sender = WalletId.of(UUID.randomUUID());
    private final WalletId receiver = WalletId.of(UUID.randomUUID());
    private final Money amount = Money.of(new BigDecimal("50"), Currency.COP);

    @Test
    void reserve_creates_transfer_in_reserved_status() {
        Transfer t = Transfer.reserve(sender, receiver, amount, "rent");
        assertThat(t.getStatus()).isEqualTo(TransferStatus.RESERVED);
        assertThat(t.getSenderWalletId()).isEqualTo(sender);
        assertThat(t.getReceiverWalletId()).isEqualTo(receiver);
        assertThat(t.getAmount()).isEqualTo(amount);
        assertThat(t.getDescription()).isEqualTo("rent");
        assertThat(t.getCreatedAt()).isNotNull();
        assertThat(t.getUpdatedAt()).isEqualTo(t.getCreatedAt());
    }

    @Test
    void rejects_same_sender_and_receiver() {
        assertThatThrownBy(() -> Transfer.reserve(sender, sender, amount, "self"))
                .isInstanceOf(InvalidTransferException.class)
                .hasMessageContaining("different");
    }

    @Test
    void rejects_non_positive_amount() {
        Money zero = Money.zero(Currency.COP);
        assertThatThrownBy(() -> Transfer.reserve(sender, receiver, zero, "zero"))
                .isInstanceOf(InvalidTransferException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void full_happy_path_transitions() {
        Transfer t = Transfer.reserve(sender, receiver, amount, "rent");
        t.markSentToBank("BANK-REF-1");
        assertThat(t.getStatus()).isEqualTo(TransferStatus.SENT_TO_BANK);
        assertThat(t.getBankReference()).isEqualTo("BANK-REF-1");
        t.markSettled();
        assertThat(t.getStatus()).isEqualTo(TransferStatus.SETTLED);
    }

    @Test
    void failed_path_from_reserved() {
        Transfer t = Transfer.reserve(sender, receiver, amount, "rent");
        t.markFailed("insufficient bank funds");
        assertThat(t.getStatus()).isEqualTo(TransferStatus.FAILED);
        assertThat(t.getFailureReason()).isEqualTo("insufficient bank funds");
    }

    @Test
    void cannot_settle_directly_from_reserved() {
        Transfer t = Transfer.reserve(sender, receiver, amount, "rent");
        assertThatThrownBy(t::markSettled)
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("RESERVED")
                .hasMessageContaining("SETTLED");
    }

    @Test
    void cannot_transition_from_terminal_state() {
        Transfer t = Transfer.reserve(sender, receiver, amount, "rent");
        t.markFailed("nope");
        assertThatThrownBy(() -> t.markSentToBank("BANK-REF"))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void settled_can_be_reversed() {
        Transfer t = Transfer.reserve(sender, receiver, amount, "rent");
        t.markSentToBank("BANK-REF");
        t.markSettled();
        t.markReversed("fraud");
        assertThat(t.getStatus()).isEqualTo(TransferStatus.REVERSED);
        assertThat(t.getFailureReason()).isEqualTo("fraud");
    }
}
