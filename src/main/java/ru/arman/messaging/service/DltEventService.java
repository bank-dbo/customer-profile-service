package ru.arman.messaging.service;

import ru.arman.entity.DltEvent;
import ru.arman.entity.DltEventStatus;
import ru.arman.messaging.dto.DltEventPageResponse;
import ru.arman.messaging.dto.DltEventRequest;
import ru.arman.pagination.CursorPosition;

import java.util.UUID;

public interface DltEventService {
    void register(DltEventRequest request);

    DltEventPageResponse findEvents(
            DltEventStatus status,
            CursorPosition cursor,
            int limit
    );

    DltEvent findById(UUID eventId);
}
