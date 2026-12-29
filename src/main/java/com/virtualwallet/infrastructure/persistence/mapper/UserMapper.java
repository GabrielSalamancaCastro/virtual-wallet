package com.virtualwallet.infrastructure.persistence.mapper;

import com.virtualwallet.domain.user.Email;
import com.virtualwallet.domain.user.User;
import com.virtualwallet.domain.user.UserId;
import com.virtualwallet.domain.user.UserStatus;
import com.virtualwallet.infrastructure.persistence.jpa.UserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id", source = "id.value")
    @Mapping(target = "email", source = "email.value")
    @Mapping(target = "passwordHash", source = "passwordHash")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    UserEntity toEntity(User user);

    default User toDomain(UserEntity entity) {
        return User.builder()
                .id(UserId.of(entity.getId()))
                .email(Email.of(entity.getEmail()))
                .phone(entity.getPhone())
                .fullName(entity.getFullName())
                .documentType(entity.getDocumentType())
                .documentNumber(entity.getDocumentNumber())
                .passwordHash(entity.getPasswordHash())
                .status(UserStatus.valueOf(entity.getStatus()))
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    @org.mapstruct.Named("statusToString")
    default String statusToString(UserStatus status) {
        return status == null ? null : status.name();
    }
}
