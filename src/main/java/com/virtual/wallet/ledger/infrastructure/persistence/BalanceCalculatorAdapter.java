package com.virtual.wallet.ledger.infrastructure.persistence;

import com.virtual.wallet.ledger.domain.port.outbound.BalanceCalculator;
import com.virtual.wallet.shared.domain.Currency;
import com.virtual.wallet.shared.domain.Money;
import org.springframework.stereotype.Component;

@Component
public class BalanceCalculatorAdapter implements BalanceCalculator {

    private final LedgerEntryJpaRepository entryJpa;
    private final AccountJpaRepository accountJpa;

    public BalanceCalculatorAdapter(LedgerEntryJpaRepository entryJpa,
                                    AccountJpaRepository accountJpa) {
        this.entryJpa = entryJpa;
        this.accountJpa = accountJpa;
    }

    @Override
    public Money calculateFromLedger(Long accountId) {
        AccountJpaEntity acc = accountJpa.findById(accountId).orElseThrow();
        Long sum = entryJpa.sumBalanceByAccountId(accountId);
        return Money.of(sum, Currency.valueOf(acc.getCurrency()));
    }
}
