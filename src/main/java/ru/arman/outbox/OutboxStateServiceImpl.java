package ru.arman.outbox;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.dto.OutboxBatchClaim;
import ru.arman.entity.OutboxEvent;
import ru.arman.entity.OutboxStatus;
import ru.arman.messaging.service.DltReplayTransactionService;
import ru.arman.repository.OutboxEventRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class OutboxStateServiceImpl implements OutboxStateService {
    private final DltReplayTransactionService dltReplayTransactionService;
    private final OutboxEventRepository repository;

    @Override
    @Transactional
    public void markAsSent(UUID eventId, String workerId) {
        OutboxEvent event = repository.findById(eventId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Outbox event not found: " + eventId));

        int updated = repository.markAsSent(
                eventId,
                workerId,
                OutboxStatus.SENT,
                Instant.now()
        );

        if (updated == 0) {
            throw new IllegalStateException(
                    "Failed to mark Outbox event as SENT: " + eventId
            );
        }

        if ("DLT_EVENT".equals(event.getAggregateType())) {
            dltReplayTransactionService.markAsReplayed(eventId);
        }
    }

    @Override
    @Transactional
    public void scheduleRetry(
            UUID eventId,
            String workerId,
            String errorMessage
    ) {
        OutboxEvent event = repository.findById(eventId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Outbox event not found: " + eventId
                ));

        if (event.getStatus() != OutboxStatus.PROCESSING
                || !workerId.equals(event.getLockOwner())) {
            throw new IllegalStateException(
                    "Outbox event is not owned by worker: " + eventId
            );
        }

        int nextAttempt = event.getAttempts() + 1;

        int maxAttempts = 5;

        OutboxStatus nextStatus = nextAttempt >= maxAttempts
                ? OutboxStatus.FAILED
                : OutboxStatus.NEW;

        long delaySeconds = Math.min(
                5L * (1L << Math.min(nextAttempt - 1, 10)),
                300L
        );

        Instant nextAttemptAt = Instant.now().plusSeconds(delaySeconds);

        String safeErrorMessage = errorMessage == null
                ? "Unknown publishing error"
                : errorMessage.substring(0, Math.min(errorMessage.length(), 1000));

        int updated = repository.scheduleRetry(
                eventId,
                workerId,
                nextStatus,
                nextAttemptAt,
                safeErrorMessage
        );

        if (updated == 0) {
            throw new IllegalStateException(
                    "Failed to schedule Outbox retry: " + eventId
            );
        }

        if (nextStatus == OutboxStatus.FAILED
                && "DLT_EVENT".equals(event.getAggregateType())) {
            dltReplayTransactionService.markAsFailed(eventId);
        }

        log.warn(
                "Outbox retry scheduled: eventId={}, attempt={}, status={}, nextAttemptAt={}",
                eventId,
                nextAttempt,
                nextStatus,
                nextAttemptAt
        );
    }

    @Override
    @Transactional
    public OutboxBatchClaim claimBatch(String workerId, int batchSize) {
        List<OutboxEvent> events = repository.findBatchForPublishing(batchSize);

        Instant now = Instant.now();

        for (OutboxEvent event : events) {
            event.setStatus(OutboxStatus.PROCESSING);
            event.setLockedAt(now);
            event.setLockOwner(workerId);
        }

        return new OutboxBatchClaim(workerId, events);
    }

    @Override
    @Transactional
    public int recoverStaleProcessing(Instant threshold) {
        int recovered = repository.recoverStaleProcessing(threshold);

        if (recovered > 0) {
            log.warn(
                    "Recovered stale Outbox events: count={}",
                    recovered
            );
        }

        return recovered;
    }
}