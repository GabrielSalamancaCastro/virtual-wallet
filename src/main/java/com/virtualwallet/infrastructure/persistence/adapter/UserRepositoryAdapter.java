package com.virtualwallet.infrastructure.persistence.adapter;

import com.virtualwallet.domain.user.Email;
import com.virtualwallet.domain.user.User;
import com.virtualwallet.domain.user.UserId;
import com.virtualwallet.domain.user.UserRepository;
import com.virtualwallet.infrastructure.persistence.jpa.UserEntity;
import com.virtualwallet.infrastructure.persistence.jpa.UserJpaRepository;
import com.virtualwallet.infrastructure.persistence.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class UserRepositoryAdapter implements UserRepository {

    private final UserJpaRepository jpa;
    private final UserMapper mapper;

    @Override
    public User save(User user) {
        UserEntity entity = mapper.toEntity(user);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(user.getCreatedAt());
        }
        entity.setUpdatedAt(user.getUpdatedAt());
        UserEntity saved = jpa.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<User> findById(UserId id) {
        return jpa.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        return jpa.findByEmail(email.value()).map(mapper::toDomain);
    }

    @Override
    public boolean existsByEmail(Email email) {
        return jpa.existsByEmail(email.value());
    }
}