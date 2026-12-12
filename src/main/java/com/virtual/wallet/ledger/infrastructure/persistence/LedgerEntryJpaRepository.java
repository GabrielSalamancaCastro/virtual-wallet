package com.virtual.wallet.ledger.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LedgerEntryJpaRepository extends JpaRepository<LedgerEntryJpaEntity, Long> {

    @Query("select e from LedgerEntryJpaEntity e where e.transactionId = :txId")
    List<LedgerEntryJpaEntity> findByTransactionId(@Param("txId") Long txId);

    @Query("""
           select coalesce(sum(case when e.direction = 'CREDIT' then e.amountMinor
                                    else -e.amountMinor end), 0)
           from LedgerEntryJpaEntity e
           where e.accountId = :accountId
           """)
    Long sumBalanceByAccountId(@Param("accountId") Long accountId);
}
