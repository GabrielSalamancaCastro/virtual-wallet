package com.virtualwallet.infrastructure.persistence.adapter;

import com.virtualwallet.AbstractPostgresTest;
import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.Transfer;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.domain.transfer.TransferRepository;
import com.virtualwallet.domain.transfer.TransferStatus;
import com.virtualwallet.domain.wallet.Wallet;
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

class TransferRepositoryAdapterTest extends AbstractPostgresTest {

    @Autowired TransferRepository transferRepository;
    @Autowired WalletRepository walletRepository;
    @Autowired UserJpaRepository userJpaRepository;

    private Wallet sender;
    private Wallet receiver;

    @BeforeEach
    void setUp() {
        UUID userId = createUser();
        sender = walletRepository.save(Wallet.createNew(userId, "W-" + UUID.randomUUID(), Currency.COP));
        receiver = walletRepository.save(Wallet.createNew(userId, "W-" + UUID.randomUUID(), Currency.COP));
    }

    @Test
    void saves_and_finds_transfer() {
        Transfer transfer = Transfer.reserve(
                sender.getId(), receiver.getId(),
                Money.of(new BigDecimal("25.00"), Currency.COP),
                "rent");

        Transfer saved = transferRepository.save(transfer);

        var found = transferRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getStatus()).isEqualTo(TransferStatus.RESERVED);
        assertThat(found.get().getAmount()).isEqualTo(Money.of(new BigDecimal("25.00"), Currency.COP));
        assertThat(found.get().getSenderWalletId()).isEqualTo(sender.getId());
        assertThat(found.get().getReceiverWalletId()).isEqualTo(receiver.getId());
    }

    @Test
    void returns_empty_when_not_found() {
        assertThat(transferRepository.findById(TransferId.newId())).isEmpty();
    }

    private UUID createUser() {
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
        return userJpaRepository.save(user).getId();
    }
}
