package ru.arman.messaging.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;
import ru.arman.messaging.dto.DltEventRequest;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;
import ru.arman.messaging.service.DltEventService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class MasterDataDltConsumer {

    private static final String BUSINESS_DLT_TOPIC = "customer-master-events-dlt";
    private static final String DESERIALIZATION_DLT_TOPIC =
            "customer-master-events-deserialization-dlt";

    private final ObjectMapper objectMapper;
    private final DltEventService dltEventService;

    @KafkaListener(
            topics = BUSINESS_DLT_TOPIC,
            groupId = "customer-profile-service-dlt",
            containerFactory = "dltKafkaListenerContainerFactory"
    )
    public void handleBusinessDlt(ConsumerRecord<String, byte[]> record) {
        try {
            CustomerMasterDataEvent event =
                    objectMapper.readValue(record.value(), CustomerMasterDataEvent.class);

            String exceptionMessage = readHeader(
                    record,
                    KafkaHeaders.DLT_EXCEPTION_MESSAGE
            );
            String correlationId = readHeader(record, "correlationId");

            log.error(
                    "Master data event moved to business DLT: eventId={}, customerId={}, eventType={}, partition={}, offset={}, exception={}",
                    event.eventId(),
                    event.customerId(),
                    event.eventType(),
                    record.partition(),
                    record.offset(),
                    exceptionMessage
            );

            dltEventService.register(
                    new DltEventRequest(event, exceptionMessage, correlationId)
            );
        } catch (JacksonException exception) {
            log.error(
                    "Could not parse business DLT record: topic={}, partition={}, offset={}",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    exception
            );
        }
    }

    @KafkaListener(
            topics = DESERIALIZATION_DLT_TOPIC,
            groupId = "customer-profile-service-dlt",
            containerFactory = "dltKafkaListenerContainerFactory"
    )
    public void handleDeserializationDlt(ConsumerRecord<String, byte[]> record) {
        String exceptionMessage = readHeader(
                record,
                KafkaHeaders.DLT_EXCEPTION_MESSAGE
        );

        log.error(
                "Malformed master data message quarantined: topic={}, originalTopic={}, partition={}, offset={}, exception={}",
                record.topic(),
                readHeader(record, KafkaHeaders.DLT_ORIGINAL_TOPIC),
                record.partition(),
                record.offset(),
                exceptionMessage
        );
    }

    private String readHeader(ConsumerRecord<String, byte[]> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null
                ? null
                : new String(header.value(), StandardCharsets.UTF_8);
    }
}
