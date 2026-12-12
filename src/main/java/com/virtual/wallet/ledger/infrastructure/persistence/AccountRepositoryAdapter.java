package com.virtual.wallet.ledger.infrastructure.persistence;

import com.virtual.wallet.ledger.domain.model.Account;
import com.virtual.wallet.ledger.domain.port.outbound.AccountRepository;
import com.virtual.wallet.shared.domain.Currency;
import com.virtual.wallet.shared.domain.Money;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AccountRepositoryAdapter implements AccountRepository {

    private final AccountJpaRepository jpa;

    public AccountRepositoryAdapter(AccountJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Account save(Account account) {
        AccountJpaEntity entity = account.getId() == null
                ? new AccountJpaEntity()
                : jpa.findById(account.getId()).orElseThrow();

        entity.setUserId(account.getUserId());
        entity.setPspId(account.getPspId());
        entity.setCurrency(account.getCurrency().name());
        entity.setBalanceMinor(account.getBalance().amountMinor());
        entity.setCreatedAt(account.getCreatedAt());
        entity.setUpdatedAt(java.time.Instant.now());

        AccountJpaEntity saved = jpa.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Account> findById(Long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Account> findByIdForUpdate(Long id) {
        return jpa.findByIdForUpdate(id).map(this::toDomain);
    }

    private Account toDomain(AccountJpaEntity e) {
        return Account.restore(
                e.getId(),
                e.getUserId(),
                e.getPspId(),
                Currency.valueOf(e.getCurrency()),
                Money.of(e.getBalanceMinor(), Currency.valueOf(e.getCurrency())),
                e.getVersion(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}