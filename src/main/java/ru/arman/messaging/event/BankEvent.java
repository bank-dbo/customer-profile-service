package ru.arman.messaging.event;

import java.time.Instant;
import java.util.UUID;

public sealed interface BankEvent
        permits ProfileCreatedEvent,
        ProfileUpdatedEvent,
        ProfileDeletedEvent {

    UUID eventId();

    UUID profileId();

    long aggregateVersion();

    Instant occurredAt();
    String eventType();
}