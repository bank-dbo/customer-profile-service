package ru.arman.messaging.event;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ProfileDeletedEvent(
        UUID eventId,
        UUID profileId,
        long aggregateVersion,
        Instant occurredAt
) implements BankEvent {
    @Override
    public String eventType() {
        return "PROFILE_DELETED";
    }
}
