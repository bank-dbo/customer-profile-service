package ru.arman.dto.response;

import ru.arman.entity.ContactChangeStatus;
import ru.arman.entity.ContactType;

import java.time.Instant;
import java.util.UUID;

public record ContactChangeRequestResponse(
        UUID id,

        UUID contactId,

        ContactType contactType,

        String newContactValue,

        ContactChangeStatus status,

        Instant expiresAt,

        Instant verifiedAt,

        Instant appliedAt,

        Instant createdAt
) {
}