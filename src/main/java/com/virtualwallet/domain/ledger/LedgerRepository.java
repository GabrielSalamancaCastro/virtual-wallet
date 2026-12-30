package com.virtualwallet.domain.ledger;

import com.virtualwallet.domain.transfer.TransferId;

import java.util.List;

public interface LedgerRepository {

    LedgerEntry save(LedgerEntry entry);

    List<LedgerEntry> findByTransferId(TransferId transferId);
}
