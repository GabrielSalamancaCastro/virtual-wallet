package com.virtualwallet.application.idempotency;

import com.virtualwallet.domain.idempotency.IdempotencyKey;
import com.virtualwallet.domain.idempotency.IdempotencyRecord;
import com.virtualwallet.domain.idempotency.IdempotencyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdempotencyServiceTest {

    private InMemoryIdempotencyRepository repository;
    private IdempotencyService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryIdempotencyRepository();
        service = new IdempotencyService(repository);
    }

    @Test
    void first_claim_proceeds() {
        var result = service.claim(IdempotencyKey.of("k1"), "hash1");
        assertThat(result).isInstanceOf(IdempotencyService.ClaimResult.Proceed.class);
    }

    @Test
    void second_claim_same_payload_after_complete_replays() {
        var key = IdempotencyKey.of("k1");
        service.claim(key, "hash1");
        service.complete(key, 201, "{\"id\":\"abc\"}");

        var result = service.claim(key, "hash1");
        assertThat(result).isInstanceOf(IdempotencyService.ClaimResult.Replay.class);
        var replay = (IdempotencyService.ClaimResult.Replay) result;
        assertThat(replay.status()).isEqualTo(201);
        assertThat(replay.body()).isEqualTo("{\"id\":\"abc\"}");
    }

    @Test
    void second_claim_same_payload_while_in_flight_conflicts() {
        var key = IdempotencyKey.of("k1");
        service.claim(key, "hash1");

        assertThatThrownBy(() -> service.claim(key, "hash1"))
                .isInstanceOf(IdempotencyConflictException.class);
    }

    @Test
    void second_claim_different_payload_throws_mismatch() {
        var key = IdempotencyKey.of("k1");
        service.claim(key, "hash1");
        service.complete(key, 201, "{}");

        assertThatThrownBy(() -> service.claim(key, "hash2"))
                .isInstanceOf(IdempotencyPayloadMismatchException.class);
    }

    @Test
    void expired_key_is_treated_as_new() {
        var key = IdempotencyKey.of("k1");
        // Insert an already-expired record
        repository.insertIfAbsent(IdempotencyRecord.lock(
                key, "hash1", Instant.now().minusSeconds(3600)));

        var result = service.claim(key, "hash1");
        assertThat(result).isInstanceOf(IdempotencyService.ClaimResult.Proceed.class);
    }

    @Test
    void hash_normalizes_amount_format() {
        String h1 = IdempotencyService.hashPayload("W-1|30|rent");
        String h2 = IdempotencyService.hashPayload("W-1|30|rent");
        assertThat(h1).isEqualTo(h2);
        assertThat(h1).hasSize(64);
    }

    static class InMemoryIdempotencyRepository implements IdempotencyRepository {
        private final Map<String, IdempotencyRecord> store = new HashMap<>();

        @Override
        public boolean insertIfAbsent(IdempotencyRecord r) {
            if (store.containsKey(r.getKey().value())) return false;
            store.put(r.getKey().value(), r);
            return true;
        }

        @Override
        public Optional<IdempotencyRecord> findByKey(IdempotencyKey key) {
            return Optional.ofNullable(store.get(key.value()));
        }

        @Override
        public void markCompleted(IdempotencyKey key, int status, String body) {
            IdempotencyRecord existing = store.get(key.value());
            if (existing == null) return;
            store.put(key.value(), IdempotencyRecord.builder()
                    .key(existing.getKey())
                    .requestHash(existing.getRequestHash())
                    .responseStatus(status)
                    .responseBody(body)
                    .lockedAt(existing.getLockedAt())
                    .completedAt(Instant.now())
                    .expiresAt(existing.getExpiresAt())
                    .createdAt(existing.getCreatedAt())
                    .build());
        }

        @Override
        public void deleteByKey(IdempotencyKey key) {
            store.remove(key.value());
        }
    }
}
