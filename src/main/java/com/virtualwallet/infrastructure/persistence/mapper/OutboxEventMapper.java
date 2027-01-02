package com.virtualwallet.infrastructure.persistence.mapper;

import com.virtualwallet.domain.outbox.OutboxEvent;
import com.virtualwallet.domain.outbox.OutboxStatus;
import com.virtualwallet.infrastructure.persistence.jpa.OutboxEventEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OutboxEventMapper {

    default OutboxEvent toDomain(OutboxEventEntity entity) {
        return OutboxEvent.builder()
                .id(entity.getId())
                .aggregateType(entity.getAggregateType())
                .aggregateId(entity.getAggregateId())
                .eventType(entity.getEventType())
                .payload(entity.getPayload())
                .status(OutboxStatus.valueOf(entity.getStatus()))
                .retryCount(entity.getRetryCount())
                .nextRetryAt(entity.getNextRetryAt())
                .lastError(entity.getLastError())
                .createdAt(entity.getCreatedAt())
                .publishedAt(entity.getPublishedAt())
                .build();
    }

    default OutboxEventEntity toEntity(OutboxEvent event) {
        return OutboxEventEntity.builder()
                .id(event.getId())
                .aggregateType(event.getAggregateType())
                .aggregateId(event.getAggregateId())
                .eventType(event.getEventType())
                .payload(event.getPayload())
                .status(event.getStatus().name())
                .retryCount(event.getRetryCount())
                .nextRetryAt(event.getNextRetryAt())
                .lastError(event.getLastError())
                .createdAt(event.getCreatedAt())
                .publishedAt(event.getPublishedAt())
                .build();
    }
}
