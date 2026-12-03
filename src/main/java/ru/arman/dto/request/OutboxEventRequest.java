package ru.arman.dto.request;

import java.util.Map;
import java.util.UUID;

public record OutboxEventRequest(
        String aggregateType,
        UUID aggregateId,
        Long aggregateVersion,
        String eventType,
        String topic,
        String eventKey,
        Map<String, Object> payload,
        String correlationId
) {
}
