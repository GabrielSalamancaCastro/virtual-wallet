package com.virtualwallet.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LedgerEntryJpaRepository extends JpaRepository<LedgerEntryEntity, Long> {

    List<LedgerEntryEntity> findByTransferId(UUID transferId);
}
