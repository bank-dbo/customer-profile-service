package ru.arman.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.entity.ProcessedEventId;
import ru.arman.repository.ProcessedEventRepository;
import ru.arman.service.ProcessedEventService;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProcessedEventServiceImpl implements ProcessedEventService {
    private final ProcessedEventRepository repository;

    @Override
    @Transactional
    public boolean tryMarkAsProcessed(
            ProcessedEventId id,
            String eventType) {
        return repository.registerIfNotProcessed(
                id.getEventId(),
                id.getConsumerName(),
                eventType
        ) == 1;
    }
}