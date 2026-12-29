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
public class LoginUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    @Transactional(readOnly = true)
    public User execute(String email, String rawPassword) {
        Email emailVo = Email.of(email);
        User user = userRepository.findByEmail(emailVo)
                .orElseThrow(() -> new InvalidCredentialsException("invalid credentials"));

        if (!passwordHasher.matches(rawPassword, user.getPasswordHash())) {
            throw new InvalidCredentialsException("invalid credentials");
        }

        if (!user.isActive()) {
            throw new InvalidCredentialsException("user is not active");
        }

        return user;
    }

    public static class InvalidCredentialsException extends DomainException {
        public InvalidCredentialsException(String message) {
            super(message);
        }
    }
}
