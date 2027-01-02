package com.virtualwallet.infrastructure.bank;

import com.virtualwallet.domain.bank.BankGateway;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.TransferId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
public class StubBankGateway implements BankGateway {

    @Override
    public BankSubmissionResult submitTransfer(TransferId transferId, Money amount, String receiverReference) {
        String bankReference = "STUB-" + UUID.randomUUID();
        log.info("STUB BANK: submitted transfer {} amount {} to {} -> ref {}",
                transferId.value(), amount, receiverReference, bankReference);
        return new BankSubmissionResult(bankReference);
    }
}