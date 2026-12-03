package ru.arman.messaging.event;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ProfileUpdatedEvent(
        UUID eventId,
        UUID profileId,
        long aggregateVersion,
        Instant occurredAt,
        Set<String> changedFields
) implements BankEvent {
    @Override
    public String eventType() {
        return "PROFILE_UPDATED";
    }
}
