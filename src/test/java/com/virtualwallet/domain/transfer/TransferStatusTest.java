package com.virtualwallet.domain.transfer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TransferStatusTest {

    @Test
    void reserved_can_go_to_sent_to_bank_or_failed() {
        assertThat(TransferStatus.RESERVED.canTransitionTo(TransferStatus.SENT_TO_BANK)).isTrue();
        assertThat(TransferStatus.RESERVED.canTransitionTo(TransferStatus.FAILED)).isTrue();
        assertThat(TransferStatus.RESERVED.canTransitionTo(TransferStatus.SETTLED)).isFalse();
        assertThat(TransferStatus.RESERVED.canTransitionTo(TransferStatus.REVERSED)).isFalse();
    }

    @Test
    void sent_to_bank_can_go_to_settled_or_failed() {
        assertThat(TransferStatus.SENT_TO_BANK.canTransitionTo(TransferStatus.SETTLED)).isTrue();
        assertThat(TransferStatus.SENT_TO_BANK.canTransitionTo(TransferStatus.FAILED)).isTrue();
        assertThat(TransferStatus.SENT_TO_BANK.canTransitionTo(TransferStatus.RESERVED)).isFalse();
    }

    @Test
    void settled_can_only_go_to_reversed() {
        assertThat(TransferStatus.SETTLED.canTransitionTo(TransferStatus.REVERSED)).isTrue();
        assertThat(TransferStatus.SETTLED.canTransitionTo(TransferStatus.FAILED)).isFalse();
    }

    @Test
    void terminal_states_cannot_transition() {
        assertThat(TransferStatus.FAILED.canTransitionTo(TransferStatus.REVERSED)).isFalse();
        assertThat(TransferStatus.REVERSED.canTransitionTo(TransferStatus.SETTLED)).isFalse();
        assertThat(TransferStatus.FAILED.isTerminal()).isTrue();
        assertThat(TransferStatus.REVERSED.isTerminal()).isTrue();
        assertThat(TransferStatus.SETTLED.isTerminal()).isFalse();
    }
}
