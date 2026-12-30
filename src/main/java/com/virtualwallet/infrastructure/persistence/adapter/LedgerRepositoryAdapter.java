package com.virtualwallet.infrastructure.persistence.adapter;

import com.virtualwallet.domain.ledger.LedgerEntry;
import com.virtualwallet.domain.ledger.LedgerRepository;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.infrastructure.persistence.jpa.LedgerEntryEntity;
import com.virtualwallet.infrastructure.persistence.jpa.LedgerEntryJpaRepository;
import com.virtualwallet.infrastructure.persistence.mapper.LedgerEntryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class LedgerRepositoryAdapter implements LedgerRepository {

    // v1: single currency (COP). Multi-currency arrives in Fase 7.
    private static final Currency DEFAULT_CURRENCY = Currency.COP;

    private final LedgerEntryJpaRepository jpa;
    private final LedgerEntryMapper mapper;

    @Override
    public LedgerEntry save(LedgerEntry entry) {
        LedgerEntryEntity entity = mapper.toEntity(entry);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(entry.getCreatedAt());
        }
        LedgerEntryEntity saved = jpa.save(entity);
        return mapper.toDomain(saved, DEFAULT_CURRENCY);
    }

    @Override
    public List<LedgerEntry> findByTransferId(TransferId transferId) {
        return mapper.toDomainList(
                jpa.findByTransferId(transferId.value()),
                DEFAULT_CURRENCY);
    }
}
