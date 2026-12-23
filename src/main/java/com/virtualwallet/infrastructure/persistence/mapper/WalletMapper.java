package com.virtualwallet.infrastructure.persistence.mapper;

import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletId;
import com.virtualwallet.domain.wallet.WalletStatus;
import com.virtualwallet.infrastructure.persistence.jpa.WalletEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.math.BigDecimal;
import java.util.UUID;

@Mapper(componentModel = "spring")
public interface WalletMapper {

    @Mapping(target = "id", source = "id.value")
    @Mapping(target = "userId", source = "userId")
    @Mapping(target = "currency", source = "currency", qualifiedByName = "currencyToString")
    @Mapping(target = "balance", source = "balance.amount")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    WalletEntity toEntity(Wallet wallet);

    default Wallet toDomain(WalletEntity entity) {
        return Wallet.builder()
                .id(WalletId.of(entity.getId()))
                .userId(entity.getUserId())
                .walletNumber(entity.getWalletNumber())
                .currency(Currency.valueOf(entity.getCurrency()))
                .balance(Money.of(entity.getBalance(), Currency.valueOf(entity.getCurrency())))
                .status(WalletStatus.valueOf(entity.getStatus()))
                .version(entity.getVersion() == null ? 0L : entity.getVersion())
                .build();
    }

    @Named("currencyToString")
    default String currencyToString(Currency currency) {
        return currency == null ? null : currency.name();
    }

    @Named("statusToString")
    default String statusToString(WalletStatus status) {
        return status == null ? null : status.name();
    }
}
