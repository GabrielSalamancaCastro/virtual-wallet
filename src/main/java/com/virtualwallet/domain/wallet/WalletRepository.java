package com.virtualwallet.domain.wallet;

import java.util.Optional;

public interface WalletRepository {

    Wallet save(Wallet wallet);

    Optional<Wallet> findById(WalletId id);

    Optional<Wallet> findByWalletNumber(String walletNumber);
}
