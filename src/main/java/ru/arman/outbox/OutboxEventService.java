package ru.arman.outbox;

import ru.arman.dto.request.OutboxEventRequest;

import java.util.UUID;

public interface OutboxEventService {
    UUID save(OutboxEventRequest request);
    UUID save(OutboxEventRequest request, UUID eventId);
}
