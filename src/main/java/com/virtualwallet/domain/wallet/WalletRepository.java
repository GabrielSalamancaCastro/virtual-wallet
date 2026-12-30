package com.virtualwallet.domain.wallet;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepository {

    Wallet save(Wallet wallet);

    Optional<Wallet> findById(WalletId id);

    Optional<Wallet> findByWalletNumber(String walletNumber);

    Optional<Wallet> findByUserId(UUID userId);
}
