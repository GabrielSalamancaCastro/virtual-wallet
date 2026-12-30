package com.virtualwallet.application.auth;

import com.virtualwallet.domain.user.Email;
import com.virtualwallet.domain.user.User;
import com.virtualwallet.domain.user.UserRepository;
import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletId;
import com.virtualwallet.domain.wallet.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegisterUserUseCaseTest {

    private InMemoryUserRepository userRepository;
    private InMemoryWalletRepository walletRepository;
    private FakePasswordHasher hasher;
    private RegisterUserUseCase useCase;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        walletRepository = new InMemoryWalletRepository();
        hasher = new FakePasswordHasher();
        useCase = new RegisterUserUseCase(userRepository, hasher, walletRepository);
    }

    @Test
    void registers_new_user_and_hashes_password() {
        User user = useCase.execute(new RegisterUserUseCase.Command(
                "a@b.com", "plain-password", "+57", "Name", "CC", "123"));

        assertThat(user.getEmail().value()).isEqualTo("a@b.com");
        assertThat(user.getPasswordHash()).isEqualTo("HASHED:plain-password");
        assertThat(userRepository.findByEmail(Email.of("a@b.com"))).isPresent();
    }

    @Test
    void rejects_duplicate_email() {
        useCase.execute(new RegisterUserUseCase.Command(
                "a@b.com", "pw", "+57", "N", "CC", "1"));

        assertThatThrownBy(() -> useCase.execute(new RegisterUserUseCase.Command(
                "a@b.com", "pw2", "+57", "N2", "CC", "2")))
                .isInstanceOf(RegisterUserUseCase.EmailAlreadyRegisteredException.class);
    }

    @Test
    void registers_user_and_creates_wallet() {
        User user = useCase.execute(new RegisterUserUseCase.Command(
                "a@b.com", "plain-password", "+57", "Name", "CC", "123"));

        assertThat(walletRepository.findByUserId(user.getId().value())).isPresent();
    }

    // --- fakes ---

    static class FakePasswordHasher implements PasswordHasher {
        @Override public String hash(String raw) { return "HASHED:" + raw; }
        @Override public boolean matches(String raw, String hashed) { return hashed.equals("HASHED:" + raw); }
    }

    static class InMemoryUserRepository implements UserRepository {
        private final Map<Email, User> store = new HashMap<>();

        @Override public User save(User user) { store.put(user.getEmail(), user); return user; }
        @Override public Optional<User> findById(com.virtualwallet.domain.user.UserId id) {
            return store.values().stream().filter(u -> u.getId().equals(id)).findFirst();
        }
        @Override public Optional<User> findByEmail(Email email) { return Optional.ofNullable(store.get(email)); }
        @Override public boolean existsByEmail(Email email) { return store.containsKey(email); }
    }

    static class InMemoryWalletRepository implements WalletRepository {
        private final Map<WalletId, Wallet> byId = new HashMap<>();

        @Override public Wallet save(Wallet w) { byId.put(w.getId(), w); return w; }
        @Override public Optional<Wallet> findById(WalletId id) { return Optional.ofNullable(byId.get(id)); }
        @Override public Optional<Wallet> findByWalletNumber(String number) {
            return byId.values().stream().filter(w -> w.getWalletNumber().equals(number)).findFirst();
        }
        @Override public Optional<Wallet> findByUserId(UUID userId) {
            return byId.values().stream().filter(w -> w.getUserId().equals(userId)).findFirst();
        }
    }
}