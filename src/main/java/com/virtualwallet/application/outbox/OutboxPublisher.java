package com.virtualwallet.application.outbox;

import com.virtualwallet.domain.bank.BankRejectedException;
import com.virtualwallet.domain.outbox.OutboxEvent;
import com.virtualwallet.domain.outbox.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxRepository outboxRepository;
    private final OutboxProperties properties;
    private final List<OutboxEventHandler> handlers;

    private Map<String, OutboxEventHandler> handlerByType;

    @jakarta.annotation.PostConstruct
    void init() {
        this.handlerByType = handlers.stream()
                .collect(Collectors.toMap(OutboxEventHandler::supportedEventType, Function.identity()));
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:1000}")
    @Transactional
    public void poll() {
        List<OutboxEvent> batch = outboxRepository.lockNextBatch(properties.batchSize());
        if (batch.isEmpty()) {
            return;
        }

        log.debug("OutboxPublisher: processing {} events", batch.size());

        for (OutboxEvent event : batch) {
            processEvent(event);
        }
    }

    private void processEvent(OutboxEvent event) {
        OutboxEventHandler handler = handlerByType.get(event.getEventType());
        if (handler == null) {
            log.error("No handler for event type {} (id={})", event.getEventType(), event.getId());
            outboxRepository.markPermanentFailure(event.getId(),
                    "no handler for event type " + event.getEventType());
            return;
        }

        try {
            handler.handle(event);
            outboxRepository.markPublished(event.getId());
        } catch (BankRejectedException ex) {
            log.warn("Event {} permanently rejected by bank: {}", event.getId(), ex.getMessage());
            outboxRepository.markPermanentFailure(event.getId(), ex.getMessage());
        } catch (Exception ex) {
            if (event.getRetryCount() >= properties.maxRetries()) {
                log.error("Event {} exceeded max retries ({}), marking permanent failure: {}",
                        event.getId(), properties.maxRetries(), ex.getMessage());
                outboxRepository.markPermanentFailure(event.getId(), ex.getMessage());
            } else {
                Instant nextRetry = Instant.now().plusSeconds(computeBackoff(event.getRetryCount()));
                log.warn("Event {} failed (retry {}), scheduling retry at {}: {}",
                        event.getId(), event.getRetryCount() + 1, nextRetry, ex.getMessage());
                outboxRepository.markForRetry(event.getId(), ex.getMessage(), nextRetry);
            }
        }
    }

    private long computeBackoff(int retryCount) {
        long exponential = properties.baseBackoffSeconds() * (1L << Math.min(retryCount, 10));
        return Math.min(exponential, properties.maxBackoffSeconds());
    }
}
