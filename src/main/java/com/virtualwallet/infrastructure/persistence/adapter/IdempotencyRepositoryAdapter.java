package com.virtualwallet.infrastructure.persistence.adapter;

import com.virtualwallet.domain.idempotency.IdempotencyKey;
import com.virtualwallet.domain.idempotency.IdempotencyRecord;
import com.virtualwallet.domain.idempotency.IdempotencyRepository;
import com.virtualwallet.infrastructure.persistence.jpa.IdempotencyKeyJpaRepository;
import com.virtualwallet.infrastructure.persistence.mapper.IdempotencyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class IdempotencyRepositoryAdapter implements IdempotencyRepository {

    private final IdempotencyKeyJpaRepository jpa;
    private final IdempotencyMapper mapper;

    @Override
    public boolean insertIfAbsent(IdempotencyRecord record) {
        int rows = jpa.insertIfAbsent(
                record.getKey().value(),
                record.getRequestHash(),
                record.getLockedAt(),
                record.getExpiresAt(),
                record.getCreatedAt());
        return rows == 1;
    }

    @Override
    public Optional<IdempotencyRecord> findByKey(IdempotencyKey key) {
        return jpa.findById(key.value()).map(mapper::toDomain);
    }

    @Override
    public void markCompleted(IdempotencyKey key, int responseStatus, String responseBody) {
        jpa.markCompleted(key.value(), responseStatus, responseBody, Instant.now());
    }

    @Override
    public void deleteByKey(IdempotencyKey key) {
        jpa.deleteById(key.value());
    }
}
