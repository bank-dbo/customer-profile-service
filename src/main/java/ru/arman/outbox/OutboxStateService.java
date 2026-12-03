package ru.arman.outbox;

import ru.arman.dto.OutboxBatchClaim;

import java.time.Instant;
import java.util.UUID;

public interface OutboxStateService {
    void markAsSent(UUID eventId, String workerId);
    void scheduleRetry(
            UUID eventId,
            String workerId,
            String errorMessage
    );
    OutboxBatchClaim claimBatch(String workerId, int batchSize);
    int recoverStaleProcessing(Instant threshold);
}
