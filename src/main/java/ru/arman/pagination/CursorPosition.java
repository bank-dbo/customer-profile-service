package ru.arman.pagination;

import java.time.Instant;
import java.util.UUID;

public record CursorPosition(
        Instant createdAt,
        UUID id
) {
}
