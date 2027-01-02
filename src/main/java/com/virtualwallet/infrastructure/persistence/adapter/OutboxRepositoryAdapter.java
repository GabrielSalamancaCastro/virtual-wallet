package com.virtualwallet.infrastructure.persistence.adapter;

import com.virtualwallet.domain.outbox.OutboxEvent;
import com.virtualwallet.domain.outbox.OutboxRepository;
import com.virtualwallet.domain.transfer.Transfer;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.domain.transfer.TransferRepository;
import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletId;
import com.virtualwallet.domain.wallet.WalletRepository;
import com.virtualwallet.infrastructure.persistence.jpa.*;
import com.virtualwallet.infrastructure.persistence.mapper.OutboxEventMapper;
import com.virtualwallet.infrastructure.persistence.mapper.TransferMapper;
import com.virtualwallet.infrastructure.persistence.mapper.WalletMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OutboxRepositoryAdapter implements OutboxRepository {

    private final OutboxEventJpaRepository jpa;
    private final OutboxEventMapper mapper;

    @Override
    public OutboxEvent save(OutboxEvent event) {
        OutboxEventEntity entity = mapper.toEntity(event);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(event.getCreatedAt());
        }
        OutboxEventEntity saved = jpa.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public List<OutboxEvent> lockNextBatch(int batchSize) {
        List<OutboxEventEntity> entities = jpa.lockNextBatch(Instant.now(), batchSize);
        if (entities.isEmpty()) {
            return List.of();
        }
        List<Long> ids = entities.stream().map(OutboxEventEntity::getId).toList();
        jpa.markProcessing(ids);
        return entities.stream().map(e -> {
            e.setStatus("PROCESSING");
            return mapper.toDomain(e);
        }).toList();
    }

    @Override
    public void markPublished(Long id) {
        jpa.markPublished(id, Instant.now());
    }

    @Override
    public void markForRetry(Long id, String error, Instant nextRetryAt) {
        jpa.markForRetry(id, error, nextRetryAt);
    }

    @Override
    public void markPermanentFailure(Long id, String error) {
        jpa.markPermanentFailure(id, error);
    }
}