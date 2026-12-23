package com.virtualwallet.infrastructure.persistence.mapper;

import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.Transfer;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.domain.transfer.TransferStatus;
import com.virtualwallet.domain.wallet.WalletId;
import com.virtualwallet.infrastructure.persistence.jpa.TransferEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface TransferMapper {

    @Mapping(target = "id", source = "id.value")
    @Mapping(target = "senderWalletId", source = "senderWalletId.value")
    @Mapping(target = "receiverWalletId", source = "receiverWalletId.value")
    @Mapping(target = "amount", source = "amount.amount")
    @Mapping(target = "currency", source = "amount.currency", qualifiedByName = "currencyToString")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    @Mapping(target = "idempotencyKey", ignore = true)
    TransferEntity toEntity(Transfer transfer);

    default Transfer toDomain(TransferEntity entity) {
        Currency currency = Currency.valueOf(entity.getCurrency());
        return Transfer.builder()
                .id(TransferId.of(entity.getId()))
                .senderWalletId(WalletId.of(entity.getSenderWalletId()))
                .receiverWalletId(WalletId.of(entity.getReceiverWalletId()))
                .amount(Money.of(entity.getAmount(), currency))
                .description(entity.getDescription())
                .status(TransferStatus.valueOf(entity.getStatus()))
                .bankReference(entity.getBankReference())
                .failureReason(entity.getFailureReason())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    @Named("currencyToString")
    default String currencyToString(Currency currency) {
        return currency == null ? null : currency.name();
    }

    @Named("statusToString")
    default String statusToString(TransferStatus status) {
        return status == null ? null : status.name();
    }
}
