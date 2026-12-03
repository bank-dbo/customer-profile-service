package ru.arman.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ProfileAuditResponse(
        UUID id,
        String entityType,
        UUID entityId,
        String operation,
        String changedBy,
        String source,
        String correlationId,
        Map<String, Object> changes,
        Instant createdAt
) {
}
