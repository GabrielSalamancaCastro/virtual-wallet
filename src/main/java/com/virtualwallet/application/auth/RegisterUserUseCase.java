package com.virtualwallet.application.auth;

import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.DomainException;
import com.virtualwallet.domain.user.Email;
import com.virtualwallet.domain.user.User;
import com.virtualwallet.domain.user.UserRepository;
import com.virtualwallet.domain.wallet.Wallet;
import com.virtualwallet.domain.wallet.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
public class RegisterUserUseCase {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final WalletRepository walletRepository;

    @Transactional
    public User execute(Command command) {
        Email email = Email.of(command.email());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException("email already registered: " + email.value());
        }

        String passwordHash = passwordHasher.hash(command.rawPassword());

        User user = User.register(
                email,
                command.phone(),
                command.fullName(),
                command.documentType(),
                command.documentNumber(),
                passwordHash);

        User savedUser = userRepository.save(user);

        Wallet wallet = Wallet.createNew(
                savedUser.getId().value(),
                generateWalletNumber(),
                Currency.COP);
        walletRepository.save(wallet);

        return savedUser;
    }

    private String generateWalletNumber() {
        int number = RANDOM.nextInt(1_000_000_000) ;
        return String.format("VW-%010d", number);
    }

    public record Command(
            String email,
            String rawPassword,
            String phone,
            String fullName,
            String documentType,
            String documentNumber) {
    }

    public static class EmailAlreadyRegisteredException extends DomainException {
        public EmailAlreadyRegisteredException(String message) {
            super(message);
        }
    }
}
