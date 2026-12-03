package ru.arman.dto.response;

import ru.arman.entity.ContactType;

import java.time.Instant;
import java.util.UUID;

public record CustomerContactResponse(
        UUID id,
        ContactType contactType,
        String contactValue,
        Boolean isPrimary,
        Boolean isVerified,
        Instant verifiedAt,
        Instant createdAt,
        Instant updatedAt
) {
}