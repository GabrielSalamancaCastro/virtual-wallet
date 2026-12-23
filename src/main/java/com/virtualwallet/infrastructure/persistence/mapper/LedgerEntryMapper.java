package com.virtualwallet.infrastructure.persistence.mapper;

import com.virtualwallet.infrastructure.persistence.jpa.LedgerEntryEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface LedgerEntryMapper {

    // LedgerEntry domain entity arrives in Fase 3b.
    // For now this mapper exists as a placeholder so the wiring is ready.
    default LedgerEntryEntity noop(LedgerEntryEntity entity) {
        return entity;
    }
}
