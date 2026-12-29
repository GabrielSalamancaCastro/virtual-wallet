package com.virtualwallet.domain.user;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    @Test
    void register_creates_active_user() {
        User user = User.register(
                Email.of("Test@Example.com"),
                "+573001112233",
                "Test User",
                "CC",
                "123456",
                "$2a$10$hash");

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isActive()).isTrue();
        assertThat(user.getEmail().value()).isEqualTo("test@example.com");
    }

    @Test
    void email_is_normalized_to_lowercase() {
        Email email = Email.of("  Test@Example.COM  ");
        assertThat(email.value()).isEqualTo("test@example.com");
    }

    @Test
    void invalid_email_throws() {
        assertThatThrownBy(() -> Email.of("not-an-email"))
                .isInstanceOf(Email.InvalidEmailException.class);
    }

    @Test
    void suspend_changes_status() {
        User user = User.register(Email.of("a@b.com"), "+57", "N", "CC", "1", "h");
        user.suspend();
        assertThat(user.getStatus()).isEqualTo(UserStatus.SUSPENDED);
        assertThat(user.isActive()).isFalse();
    }
}
