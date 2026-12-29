package com.virtualwallet.application.auth;

import com.virtualwallet.domain.shared.DomainException;
import com.virtualwallet.domain.user.Email;
import com.virtualwallet.domain.user.User;
import com.virtualwallet.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegisterUserUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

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

        return userRepository.save(user);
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
