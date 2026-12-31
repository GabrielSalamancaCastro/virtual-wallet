package com.virtualwallet.application.idempotency;

import com.virtualwallet.domain.idempotency.IdempotencyKey;
import com.virtualwallet.domain.idempotency.IdempotencyRecord;
import com.virtualwallet.domain.idempotency.IdempotencyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class IdempotencyService {

    public static final Duration TTL = Duration.ofHours(24);

    private final IdempotencyRepository repository;

    /**
     * Result of trying to claim an idempotency key:
     * - PROCEED: we own the lock, execute the handler
     * - REPLAY: key completed, return cached response
     * - CONFLICT: key in flight, return 409
     */
    public sealed interface ClaimResult {

        record Proceed(IdempotencyKey key) implements ClaimResult {}
        record Replay(int status, String body) implements ClaimResult {}
    }

    @Transactional
    public ClaimResult claim(IdempotencyKey key, String requestHash) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(TTL);

        // 1. Try to claim the lock atomically
        IdempotencyRecord newRecord = IdempotencyRecord.lock(key, requestHash, expiresAt);
        boolean inserted = repository.insertIfAbsent(newRecord);
        if (inserted) {
            return new ClaimResult.Proceed(key);
        }

        // 2. Key exists. Read it.
        IdempotencyRecord existing = repository.findByKey(key)
                .orElseThrow(() -> new IllegalStateException(
                        "idempotency key " + key.value() + " exists but could not be loaded"));

        // 3. Expired keys are treated as new
        if (existing.isExpired(now)) {
            repository.deleteByKey(key);
            boolean reinserted = repository.insertIfAbsent(newRecord);
            if (reinserted) {
                return new ClaimResult.Proceed(key);
            }
            // Lost a race with another thread that also deleted+reinserted.
            // Fall through to the conflict/complete check below.
            existing = repository.findByKey(key).orElseThrow();
        }

        // 4. Payload mismatch: same key, different request
        if (!existing.matchesPayload(requestHash)) {
            throw new IdempotencyPayloadMismatchException(
                    "idempotency key reused with a different payload");
        }

        // 5. Completed: replay the cached response
        if (existing.isCompleted()) {
            return new ClaimResult.Replay(existing.getResponseStatus(), existing.getResponseBody());
        }

        // 6. In flight: conflict
        throw new IdempotencyConflictException(
                "a request with this idempotency key is already in progress");
    }

    public void complete(IdempotencyKey key, int status, String body) {
        repository.markCompleted(key, status, body);
    }

    public void release(IdempotencyKey key) {
        repository.deleteByKey(key);
    }

    public static String hashPayload(String canonicalPayload) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(canonicalPayload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
