package com.virtual.wallet.ledger.domain.port.outbound;

import com.virtual.wallet.ledger.domain.model.Account;

import java.util.Optional;

public interface AccountRepository {
    Account save(Account account);
    Optional<Account> findById(Long id);
    /** SELECT ... FOR UPDATE — Block the Row until the commit. */
    Optional<Account> findByIdForUpdate(Long id);
}
