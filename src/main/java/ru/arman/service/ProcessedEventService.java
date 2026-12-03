package ru.arman.service;

import ru.arman.entity.ProcessedEventId;

public interface ProcessedEventService {
    boolean tryMarkAsProcessed(
            ProcessedEventId id,
            String eventType
    );
}
