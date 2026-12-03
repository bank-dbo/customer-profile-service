package ru.arman.messaging.dto;

import ru.arman.messaging.event.integration.CustomerMasterDataEvent;

public record DltEventRequest(
        CustomerMasterDataEvent event,
        String exceptionMessage,
        String correlationId
) {
}
