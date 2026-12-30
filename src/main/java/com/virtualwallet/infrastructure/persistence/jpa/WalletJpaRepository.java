package com.virtualwallet.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WalletJpaRepository extends JpaRepository<WalletEntity, UUID> {

    Optional<WalletEntity> findByWalletNumber(String walletNumber);

    Optional<WalletEntity> findByUserId(UUID userId);
}
