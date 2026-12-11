package ru.arman.messaging.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.entity.DltEvent;
import ru.arman.entity.DltEventStatus;
import ru.arman.messaging.dto.DltEventPageResponse;
import ru.arman.messaging.dto.DltEventRequest;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;
import ru.arman.messaging.service.DltEventService;
import ru.arman.metrics.CustomerProfileMetrics;
import ru.arman.pagination.CursorCodec;
import ru.arman.pagination.CursorPosition;
import ru.arman.repository.DltEventRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class DltEventServiceImpl implements DltEventService {
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final DltEventRepository repository;
    private final ObjectMapper objectMapper;
    private final CursorCodec cursorCodec;
    private final CustomerProfileMetrics metrics;

    @Override
    @Transactional
    public void register(DltEventRequest request) {
        CustomerMasterDataEvent event = request.event();

        try {
            String payload = objectMapper.writeValueAsString(event);

            repository.registerOrUpdate(
                    event.eventId(),
                    event.eventType(),
                    payload,
                    request.exceptionMessage(),
                    request.correlationId()
            );

            metrics.dltEventRegistered();

            log.info(
                    "DLT event registered or updated: eventId={}, eventType={}",
                    event.eventId(),
                    event.eventType()
            );

        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Failed to serialize DLT event: " + event.eventId(),
                    exception
            );
        }
    }

    @Override
    public DltEventPageResponse findEvents(
            DltEventStatus status,
            CursorPosition cursor,
            int limit) {
        limit = limit <= 0 ? DEFAULT_PAGE_SIZE : limit;
        limit = Math.min(limit, MAX_PAGE_SIZE);

        int fetchLimit = limit + 1;

        List<DltEvent> events;

        if (cursor == null) {
            events = repository.findFirstBatch(
                    status.name(),
                    fetchLimit
            );
        } else {
            events = repository.findNextBatch(
                    status.name(),
                    cursor.createdAt(),
                    cursor.id(),
                    fetchLimit
            );
        }

        boolean hasNext = events.size() > limit;

        if (hasNext) {
            events = new ArrayList<>(events.subList(0, limit));
        }

        String encodedCursor = null;

        if (hasNext && !events.isEmpty()) {
            DltEvent lastEvent = events.getLast();

            CursorPosition nextCursor = new CursorPosition(
                    lastEvent.getCreatedAt(),
                    lastEvent.getEventId()
            );

            encodedCursor = cursorCodec.encode(nextCursor);
        }

        return new DltEventPageResponse(
                events,
                encodedCursor,
                hasNext
        );
    }

    @Override
    public DltEvent findById(UUID eventId) {
        return repository.findById(eventId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "DLT event not found: " + eventId
                ));
    }
}