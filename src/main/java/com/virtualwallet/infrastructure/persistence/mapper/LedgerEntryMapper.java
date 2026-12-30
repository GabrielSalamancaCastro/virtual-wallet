package com.virtualwallet.infrastructure.persistence.mapper;

import com.virtualwallet.domain.ledger.LedgerEntry;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.domain.wallet.WalletId;
import com.virtualwallet.infrastructure.persistence.jpa.LedgerEntryEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface LedgerEntryMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "transferId", source = "transferId.value")
    @Mapping(target = "walletId", source = "walletId.value")
    @Mapping(target = "entryType", source = "entryType", qualifiedByName = "entryTypeToString")
    @Mapping(target = "amount", source = "amount.amount")
    @Mapping(target = "balanceAfter", source = "balanceAfter.amount")
    @Mapping(target = "createdAt", source = "createdAt")
    LedgerEntryEntity toEntity(LedgerEntry entry);

    default LedgerEntry toDomain(LedgerEntryEntity entity, Currency currency) {
        return LedgerEntry.builder()
                .id(entity.getId())
                .transferId(TransferId.of(entity.getTransferId()))
                .walletId(WalletId.of(entity.getWalletId()))
                .entryType(LedgerEntry.EntryType.valueOf(entity.getEntryType()))
                .amount(Money.of(entity.getAmount(), currency))
                .balanceAfter(Money.of(entity.getBalanceAfter(), currency))
                .createdAt(entity.getCreatedAt())
                .build();
    }

    default List<LedgerEntry> toDomainList(List<LedgerEntryEntity> entities, Currency currency) {
        return entities.stream().map(e -> toDomain(e, currency)).toList();
    }

    @org.mapstruct.Named("entryTypeToString")
    default String entryTypeToString(LedgerEntry.EntryType type) {
        return type == null ? null : type.name();
    }
}
