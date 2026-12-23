package com.virtualwallet.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerEntryJpaRepository extends JpaRepository<LedgerEntryEntity, Long> {
}
