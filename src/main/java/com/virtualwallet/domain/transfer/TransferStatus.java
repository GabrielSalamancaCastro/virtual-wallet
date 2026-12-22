package com.virtualwallet.domain.transfer;

import java.util.EnumSet;
import java.util.Set;

public enum TransferStatus {

    RESERVED,
    SENT_TO_BANK,
    SETTLED,
    FAILED,
    REVERSED;

    public boolean canTransitionTo(TransferStatus next) {
        return switch (this) {
            case RESERVED -> next == SENT_TO_BANK || next == FAILED;
            case SENT_TO_BANK -> next == SETTLED || next == FAILED;
            case SETTLED -> next == REVERSED;
            case FAILED, REVERSED -> false;
        };
    }

    public Set<TransferStatus> allowedNext() {
        return switch (this) {
            case RESERVED -> EnumSet.of(SENT_TO_BANK, FAILED);
            case SENT_TO_BANK -> EnumSet.of(SETTLED, FAILED);
            case SETTLED -> EnumSet.of(REVERSED);
            case FAILED, REVERSED -> EnumSet.noneOf(TransferStatus.class);
        };
    }

    public boolean isTerminal() {
        return this == FAILED || this == REVERSED;
    }
}
