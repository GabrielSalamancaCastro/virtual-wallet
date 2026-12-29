package com.virtualwallet.domain.user;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;

@Getter
public class User {

    private final UserId id;
    private final Email email;
    private final String phone;
    private final String fullName;
    private final String documentType;
    private final String documentNumber;
    private final String passwordHash;
    private UserStatus status;
    private final Instant createdAt;
    private Instant updatedAt;

    @Builder
    private User(UserId id,
                 Email email,
                 String phone,
                 String fullName,
                 String documentType,
                 String documentNumber,
                 String passwordHash,
                 UserStatus status,
                 Instant createdAt,
                 Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.email = Objects.requireNonNull(email, "email must not be null");
        this.phone = Objects.requireNonNull(phone, "phone must not be null");
        this.fullName = Objects.requireNonNull(fullName, "fullName must not be null");
        this.documentType = Objects.requireNonNull(documentType, "documentType must not be null");
        this.documentNumber = Objects.requireNonNull(documentNumber, "documentNumber must not be null");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        this.status = status == null ? UserStatus.ACTIVE : status;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = updatedAt == null ? createdAt : updatedAt;
    }

    public static User register(Email email,
                                String phone,
                                String fullName,
                                String documentType,
                                String documentNumber,
                                String passwordHash) {
        Instant now = Instant.now();
        return User.builder()
                .id(UserId.newId())
                .email(email)
                .phone(phone)
                .fullName(fullName)
                .documentType(documentType)
                .documentNumber(documentNumber)
                .passwordHash(passwordHash)
                .status(UserStatus.ACTIVE)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public void suspend() {
        if (status == UserStatus.CLOSED) {
            throw new IllegalStateException("cannot suspend a closed user");
        }
        this.status = UserStatus.SUSPENDED;
        this.updatedAt = Instant.now();
    }

    public void close() {
        this.status = UserStatus.CLOSED;
        this.updatedAt = Instant.now();
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }
}
