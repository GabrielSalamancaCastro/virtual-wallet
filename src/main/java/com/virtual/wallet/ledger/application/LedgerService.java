package com.virtual.wallet.ledger.application;

import com.virtual.wallet.ledger.domain.model.Account;
import com.virtual.wallet.ledger.domain.model.Transaction;
import com.virtual.wallet.ledger.domain.port.outbound.AccountRepository;
import com.virtual.wallet.ledger.domain.port.outbound.BalanceCalculator;
import com.virtual.wallet.ledger.domain.port.outbound.TransactionRepository;
import com.virtual.wallet.shared.domain.Money;
import com.virtual.wallet.shared.domain.exception.AccountNotFoundException;


/**
 * Orquesta el registro de una transferencia en el libro mayor.
 * NO maneja HTTP ni mensajería: eso es infraestructura.
 */
public class LedgerService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BalanceCalculator balanceCalculator;

    public LedgerService(AccountRepository accountRepository,
                         TransactionRepository transactionRepository,
                         BalanceCalculator balanceCalculator) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.balanceCalculator = balanceCalculator;
    }

    /**
     * Register a transaction. It must be executed inside a ACID transaction
     * Deterministic Locking to avoid deadlocks
     */
    public Transaction postTransfer(PostTransferCommand cmd) {
        // 1. Idempotence: If already exists, return the existing one
        var existing = transactionRepository
                .findByIdempotencyKey(cmd.idempotencyKey());
        if (existing.isPresent()) {
            return existing.get();
        }

        // 2. Lock accounts in Deterministic Order
        Long first = Math.min(cmd.fromAccountId(), cmd.toAccountId());
        Long second = Math.max(cmd.fromAccountId(), cmd.toAccountId());

        Account firstAccount = accountRepository.findByIdForUpdate(first)
                .orElseThrow(() -> new AccountNotFoundException(first));
        Account secondAccount = accountRepository.findByIdForUpdate(second)
                .orElseThrow(() -> new AccountNotFoundException(second));

        Account from = firstAccount.getId().equals(cmd.fromAccountId())
                ? firstAccount : secondAccount;
        Account to = firstAccount.getId().equals(cmd.toAccountId())
                ? firstAccount : secondAccount;

        // 3. Validate Currency
        if (from.getCurrency() != cmd.amount().currency()
                || to.getCurrency() != cmd.amount().currency()) {
            throw new IllegalArgumentException("Currency mismatch");
        }

        // 4. Business Rule: Insufficient Balance
        from.debit(cmd.amount());
        to.credit(cmd.amount());

        // 5. Write Book
        Transaction tx = Transaction.create(cmd.idempotencyKey());
        tx.postDebit(from.getId(), cmd.amount());
        tx.postCredit(to.getId(), cmd.amount());
        tx.commit();                       // Validate Invariant

        Transaction saved = transactionRepository.save(tx);

        // 6. Update balance cache
        accountRepository.save(from);
        accountRepository.save(to);

        return saved;
    }

    /**
     * Recalculate Balance from Ledger and compare it with cache
     * Useful for a reconciliation job or testing
     */
    public boolean verifyBalance(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        Money fromLedger = balanceCalculator.calculateFromLedger(accountId);
        return fromLedger.equals(account.getBalance());
    }
}
