package com.virtual.wallet.ledger.infrastructure.config;

import com.virtual.wallet.ledger.application.LedgerService;
import com.virtual.wallet.ledger.domain.port.outbound.AccountRepository;
import com.virtual.wallet.ledger.domain.port.outbound.BalanceCalculator;
import com.virtual.wallet.ledger.domain.port.outbound.TransactionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LedgerConfig {

    @Bean
    public LedgerService ledgerService(AccountRepository accountRepository,
                                       TransactionRepository transactionRepository,
                                       BalanceCalculator balanceCalculator) {
        return new LedgerService(accountRepository, transactionRepository, balanceCalculator);
    }
}