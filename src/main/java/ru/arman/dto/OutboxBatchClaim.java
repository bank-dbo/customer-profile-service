package ru.arman.dto;

import ru.arman.entity.OutboxEvent;

import java.util.List;

public record OutboxBatchClaim(
        String workerId,
        List<OutboxEvent> events
) {
}
