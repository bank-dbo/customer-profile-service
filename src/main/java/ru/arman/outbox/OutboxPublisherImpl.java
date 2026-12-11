package ru.arman.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;
import ru.arman.entity.OutboxEvent;
import ru.arman.messaging.event.BankEvent;
import ru.arman.messaging.event.ProfileCreatedEvent;
import ru.arman.messaging.event.ProfileDeletedEvent;
import ru.arman.messaging.event.ProfileUpdatedEvent;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxPublisherImpl implements OutboxPublisher {
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    public boolean publish(OutboxEvent event) {
        Object message = "DLT_EVENT".equals(event.getAggregateType())
                ? event.getPayload()
                : toBankEvent(event.getEventType(), event.getPayload());

        ProducerRecord<String, Object> record = new ProducerRecord<>(
                event.getTopic(),
                event.getEventKey(),
                message
        );

        record.headers().add(
                "outboxId",
                event.getId().toString().getBytes(StandardCharsets.UTF_8)
        );

        if (event.getCorrelationId() != null) {
            record.headers().add(
                    "correlationId",
                    event.getCorrelationId().getBytes(StandardCharsets.UTF_8)
            );
        }

        if ("DLT_EVENT".equals(event.getAggregateType())) {
            record.headers().add(
                    "replayId",
                    event.getId().toString().getBytes(StandardCharsets.UTF_8)
            );
        }

        try {
            SendResult<String, Object> result =
                    kafkaTemplate.send(record).get(10, TimeUnit.SECONDS);

            log.info(
                    "Outbox event published: outboxId={}, topic={}, partition={}, offset={}",
                    event.getId(),
                    event.getTopic(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset()
            );

            return true;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.error("Outbox publishing interrupted: outboxId={}", event.getId(), exception);
            return false;

        } catch (ExecutionException | TimeoutException exception) {
            log.error("Outbox publishing failed: outboxId={}", event.getId(), exception);
            return false;
        }
    }

    private BankEvent toBankEvent(
            String eventType,
            Map<String, Object> payload
    ) {
        return switch (eventType) {
            case "PROFILE_CREATED" ->
                    objectMapper.convertValue(payload, ProfileCreatedEvent.class);

            case "PROFILE_UPDATED" ->
                    objectMapper.convertValue(payload, ProfileUpdatedEvent.class);

            case "PROFILE_DELETED" ->
                    objectMapper.convertValue(payload, ProfileDeletedEvent.class);

            default -> throw new IllegalArgumentException(
                    "Unsupported event type: " + eventType
            );
        };
    }
}