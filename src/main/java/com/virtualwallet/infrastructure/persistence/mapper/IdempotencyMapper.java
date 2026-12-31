package com.virtualwallet.infrastructure.persistence.mapper;

import com.virtualwallet.domain.idempotency.IdempotencyKey;
import com.virtualwallet.domain.idempotency.IdempotencyRecord;
import com.virtualwallet.infrastructure.persistence.jpa.IdempotencyKeyEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface IdempotencyMapper {

    @Mapping(target = "idempotencyKey", source = "key.value")
    IdempotencyKeyEntity toEntity(IdempotencyRecord record);

    default IdempotencyRecord toDomain(IdempotencyKeyEntity entity) {
        return IdempotencyRecord.builder()
                .key(IdempotencyKey.of(entity.getIdempotencyKey()))
                .requestHash(entity.getRequestHash())
                .responseStatus(entity.getResponseStatus())
                .responseBody(entity.getResponseBody())
                .lockedAt(entity.getLockedAt())
                .completedAt(entity.getCompletedAt())
                .expiresAt(entity.getExpiresAt())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
