package com.virtualwallet.infrastructure.persistence.adapter;

import com.virtualwallet.domain.transfer.Transfer;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.domain.transfer.TransferRepository;
import com.virtualwallet.infrastructure.persistence.jpa.TransferEntity;
import com.virtualwallet.infrastructure.persistence.jpa.TransferJpaRepository;
import com.virtualwallet.infrastructure.persistence.mapper.TransferMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TransferRepositoryAdapter implements TransferRepository {

    private final TransferJpaRepository jpa;
    private final TransferMapper mapper;

    @Override
    public Transfer save(Transfer transfer) {
        TransferEntity entity = mapper.toEntity(transfer);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(transfer.getCreatedAt());
        }
        entity.setUpdatedAt(Instant.now());
        TransferEntity saved = jpa.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Transfer> findById(TransferId id) {
        return jpa.findById(id.value()).map(mapper::toDomain);
    }
}
