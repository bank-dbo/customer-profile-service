package ru.arman.messaging.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.dto.request.OutboxEventRequest;
import ru.arman.entity.DltEvent;
import ru.arman.entity.DltEventStatus;
import ru.arman.messaging.service.DltReplayTransactionService;
import ru.arman.metrics.CustomerProfileMetrics;
import ru.arman.outbox.OutboxEventService;
import ru.arman.repository.DltEventRepository;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DltReplayTransactionServiceImpl implements DltReplayTransactionService {
    private final DltEventRepository dltEventRepository;
    private final OutboxEventService outboxEventService;
    private final CustomerProfileMetrics metrics;

    @Override
    @Transactional
    public void claimForReplay(UUID eventId) {
        UUID replayId = UUID.randomUUID();

        int claimed = dltEventRepository.claimForReplay(
                eventId,
                replayId
        );

        if (claimed == 0) {
            throw new IllegalStateException(
                    "DLT event is not available for replay: " + eventId
            );
        }

        DltEvent dltEvent = dltEventRepository.findById(eventId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "DLT event not found: " + eventId));

        Map<String, Object> payload = dltEvent.getPayload();

        OutboxEventRequest request = new OutboxEventRequest(
                "DLT_EVENT",
                dltEvent.getEventId(),
                0L,
                dltEvent.getEventType(),
                "customer-master-events",
                dltEvent.getEventId().toString(),
                payload,
                dltEvent.getCorrelationId()
        );

        outboxEventService.save(request, replayId);
        metrics.dltReplayRequested();
    }

    @Override
    @Transactional
    public void markAsReplayed(UUID replayId) {
        int updated = dltEventRepository.markAsReplayed(
                replayId,
                Instant.now(),
                DltEventStatus.REPLAYING,
                DltEventStatus.REPLAYED
        );

        if (updated == 0) {
            throw new IllegalStateException(
                    "Failed to mark DLT event as REPLAYED for replayId: " + replayId
            );
        }

        metrics.dltReplayPublished();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markAsFailed(UUID replayId) {
        int updated = dltEventRepository.markAsFailed(
                replayId,
                DltEventStatus.REPLAYING,
                DltEventStatus.FAILED
        );

        if (updated == 0) {
            throw new IllegalStateException(
                    "Failed to mark DLT event as FAILED for replayId: " + replayId
            );
        }

        metrics.dltReplayPublishFailed();
    }
}