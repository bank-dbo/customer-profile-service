package ru.arman.messaging.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.entity.ProcessedEventId;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;
import ru.arman.service.CustomerProfileService;
import ru.arman.service.ProcessedEventService;

@Service
@RequiredArgsConstructor
public class MasterDataEventProcessor {

    private final ProcessedEventService processedEventService;
    private final CustomerProfileService customerProfileService;

    @Transactional
    public boolean process(
            CustomerMasterDataEvent event,
            String consumerName
    ) {
        ProcessedEventId id = new ProcessedEventId(
                event.eventId(),
                consumerName
        );

        boolean firstProcessing = processedEventService.tryMarkAsProcessed(
                id,
                event.eventType()
        );

        if (!firstProcessing) {
            return false;
        }

        customerProfileService.applyMasterDataUpdate(event);

        return true;
    }
}