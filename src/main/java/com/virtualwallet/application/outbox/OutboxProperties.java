package com.virtualwallet.application.outbox;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.outbox")
public record OutboxProperties(
        int batchSize,
        long pollIntervalMs,
        long baseBackoffSeconds,
        long maxBackoffSeconds,
        int maxRetries) {
}
