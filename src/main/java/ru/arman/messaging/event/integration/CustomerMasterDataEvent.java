package ru.arman.messaging.event.integration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.UUID;

public record CustomerMasterDataEvent(
        @NotNull
        UUID eventId,

        @NotBlank
        String eventType,

        @NotNull
        UUID customerId,

        @Positive
        long aggregateVersion,

        @NotBlank
        String sourceSystem,

        @NotNull
        Instant occurredAt,

        @NotNull
        @Valid
        CustomerMasterDataPayload payload
) {
}