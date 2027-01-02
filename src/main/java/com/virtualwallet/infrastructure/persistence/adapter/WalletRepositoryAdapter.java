package com.virtualwallet.infrastructure.persistence.adapter;

import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletId;
import com.virtualwallet.domain.wallet.WalletRepository;
import com.virtualwallet.infrastructure.persistence.jpa.WalletEntity;
import com.virtualwallet.infrastructure.persistence.jpa.WalletJpaRepository;
import com.virtualwallet.infrastructure.persistence.mapper.WalletMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WalletRepositoryAdapter implements WalletRepository {

    private final WalletJpaRepository jpa;
    private final WalletMapper mapper;

    @Override
    public Wallet save(Wallet wallet) {
        WalletEntity entity = mapper.toEntity(wallet);
        // created_at / updated_at are required NOT NULL; set them here for Fase 2.
        // In Fase 3b the use case or a JPA @PrePersist listener will own them.
        var now = java.time.Instant.now();
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(now);
        }
        entity.setUpdatedAt(now);
        WalletEntity saved = jpa.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Wallet> findById(WalletId id) {
        return jpa.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public Optional<Wallet> findByWalletNumber(String walletNumber) {
        return jpa.findByWalletNumber(walletNumber).map(mapper::toDomain);
    }

    @Override
    public Optional<Wallet> findByUserId(UUID userId) {
        return jpa.findByUserId(userId).map(mapper::toDomain);
    }
}