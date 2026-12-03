package ru.arman.messaging.event;

import java.time.Instant;
import java.util.UUID;

public record ProfileCreatedEvent(UUID eventId,
                                  UUID profileId,
                                  long aggregateVersion,
                                  Instant occurredAt) implements BankEvent {
    @Override
    public String eventType() {
        return "PROFILE_CREATED";
    }
}
