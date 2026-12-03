package ru.arman.outbox;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.dto.request.OutboxEventRequest;
import ru.arman.entity.OutboxEvent;
import ru.arman.entity.OutboxStatus;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OutboxEventServiceImpl implements OutboxEventService {

    private final EntityManager entityManager;

    @Override
    @Transactional
    public UUID save(OutboxEventRequest request) {
        return save(request, UUID.randomUUID());
    }


    @Override
    @Transactional
    public UUID save(OutboxEventRequest request, UUID eventId) {
        OutboxEvent event = new OutboxEvent();

        event.setId(eventId);
        event.setAggregateType(request.aggregateType());
        event.setAggregateId(request.aggregateId());
        event.setAggregateVersion(request.aggregateVersion());
        event.setEventType(request.eventType());
        event.setTopic(request.topic());
        event.setEventKey(request.eventKey());
        event.setPayload(request.payload());
        event.setCorrelationId(request.correlationId());
        event.setStatus(OutboxStatus.NEW);
        event.setAttempts(0);
        event.setNextAttemptAt(Instant.now());

        entityManager.persist(event);

        return event.getId();
    }
}
