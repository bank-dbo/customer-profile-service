package ru.arman.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.arman.dto.OutboxBatchClaim;
import ru.arman.entity.OutboxEvent;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxWorkerImpl implements OutboxWorker {
    private static final long PROCESSING_TIMEOUT_MINUTES = 3;
    private static final int BATCH_SIZE = 10;

    private final OutboxPublisher publisher;
    private final OutboxStateService stateService;

    private final String workerId = System.getenv().getOrDefault("HOSTNAME", "local");

    @Scheduled(
            initialDelayString = "${outbox.worker.initial-delay:0}",
            fixedDelayString = "${outbox.worker.fixed-delay:1000}"
    )
    @Override
    public void processBatch() {
        Instant threshold = Instant.now().minus(PROCESSING_TIMEOUT_MINUTES, ChronoUnit.MINUTES);
        stateService.recoverStaleProcessing(threshold);

        OutboxBatchClaim batch = stateService.claimBatch(workerId, BATCH_SIZE);
        if (batch.events().isEmpty()) {
            return;
        }

        log.info("Outbox batch claimed: workerId={}, batchSize={}", workerId, batch.events().size());

        for (OutboxEvent event : batch.events()) {
            processSingleEvent(event);
        }
    }

    private void processSingleEvent(OutboxEvent event) {
        try {
            boolean published = publisher.publish(event);
            if (!published) {
                handleFailure(event.getId(), "Kafka publishing returned false");
                return;
            }
            stateService.markAsSent(event.getId(), workerId);
        } catch (Exception ex) {
            log.error("Failed to publish or mark Outbox event: eventId={}, workerId={}", event.getId(), workerId, ex);
            String errorMessage = Objects.toString(ex.getMessage(), ex.getClass().getSimpleName());
            handleFailure(event.getId(), errorMessage);
        }
    }

    private void handleFailure(UUID eventId, String reason) {
        try {
            stateService.scheduleRetry(eventId, workerId, reason);
        } catch (Exception stateEx) {
            log.error("Failed to schedule Outbox retry: eventId={}, workerId={}", eventId, workerId, stateEx);
        }
    }
}