package com.virtualwallet.domain.transfer;

import java.util.Optional;

public interface TransferRepository {

    Transfer save(Transfer transfer);

    Optional<Transfer> findById(TransferId id);
}
