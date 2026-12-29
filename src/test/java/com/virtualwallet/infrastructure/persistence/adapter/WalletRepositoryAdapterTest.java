package com.virtualwallet.infrastructure.persistence.adapter;

import com.virtualwallet.AbstractPostgresTest;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletId;
import com.virtualwallet.domain.wallet.WalletRepository;
import com.virtualwallet.infrastructure.persistence.jpa.UserEntity;
import com.virtualwallet.infrastructure.persistence.jpa.UserJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WalletRepositoryAdapterTest extends AbstractPostgresTest {

    @Autowired WalletRepository walletRepository;
    @Autowired UserJpaRepository userJpaRepository;

    private UUID userId;

    @BeforeEach
    void setUp() {
        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .email("user-" + UUID.randomUUID() + "@test.com")
                .phone("+57" + (1000000000L + (long) (Math.random() * 899999999L)))
                .fullName("Test User")
                .documentType("CC")
                .documentNumber("DOC-" + UUID.randomUUID())
                .passwordHash("$2a$10$dummy-hash-for-tests")
                .status("ACTIVE")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        userId = userJpaRepository.save(user).getId();
    }

    @Test
    void saves_and_finds_wallet_by_id() {
        Wallet wallet = Wallet.createNew(userId, "W-" + UUID.randomUUID(), Currency.COP);
        wallet.credit(Money.of(new BigDecimal("150.50"), Currency.COP));

        Wallet saved = walletRepository.save(wallet);

        var found = walletRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getWalletNumber()).isEqualTo(wallet.getWalletNumber());
        assertThat(found.get().getBalance()).isEqualTo(Money.of(new BigDecimal("150.50"), Currency.COP));
        assertThat(found.get().getUserId()).isEqualTo(userId);
        assertThat(found.get().getVersion()).isEqualTo(1L);
    }

    @Test
    void finds_by_wallet_number() {
        Wallet wallet = Wallet.createNew(userId, "W-" + UUID.randomUUID(), Currency.COP);
        Wallet saved = walletRepository.save(wallet);

        var found = walletRepository.findByWalletNumber(saved.getWalletNumber());
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
    }

    @Test
    void returns_empty_when_not_found() {
        assertThat(walletRepository.findById(WalletId.newId())).isEmpty();
        assertThat(walletRepository.findByWalletNumber("does-not-exist")).isEmpty();
    }
}
