package ru.arman.messaging.dto;

import ru.arman.entity.DltEvent;
import ru.arman.pagination.CursorPosition;

import java.util.List;

public record DltEventPageResponse(
        List<DltEvent> content,
        String nextCursor,
        boolean hasNext
) {
}
