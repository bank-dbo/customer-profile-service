package ru.arman.messaging.consumer;

import io.micrometer.tracing.BaggageInScope;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.stereotype.Component;
import ru.arman.messaging.dto.DltEventRequest;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;
import ru.arman.messaging.service.DltEventService;
import ru.arman.messaging.service.DltReplayTransactionService;
import ru.arman.metrics.CustomerProfileMetrics;
import ru.arman.messaging.service.impl.MasterDataEventProcessor;
import ru.arman.service.impl.CorrelationIdProvider;

import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProfileEventConsumer {
    private static final String CONSUMER_NAME = "customer-profile-service";
    private static final Pattern VALID_CORRELATION_ID =
            Pattern.compile("[a-zA-Z0-9._-]{1,100}");

    private final CorrelationIdProvider correlationIdProvider;
    private final MasterDataEventProcessor masterDataEventProcessor;
    private final DltEventService dltEventService;
    private final DltReplayTransactionService dltReplayTransactionService;
    private final CustomerProfileMetrics metrics;

    @RetryableTopic(
            attempts = "4",
            backOff = @BackOff(
                    delay = 1_000,
                    multiplier = 2.0,
                    maxDelay = 4_000
            ),
            exclude = {IllegalArgumentException.class, MethodArgumentNotValidException.class},
            dltTopicSuffix = "-dlt",
            numPartitions = "3",
            replicationFactor = "1"
    )
    @KafkaListener(
            topics = "customer-master-events",
            containerFactory = "customerMasterDataKafkaListenerContainerFactory"
    )
    public void consume(
            @Valid CustomerMasterDataEvent event,
            @Header(name = "replayId", required = false) String replayId,
            @Header(name = "correlationId", required = false) String correlationId
    ) {
        if (!"ABS".equals(event.sourceSystem())) {
            throw new IllegalArgumentException(
                    "Недопустимый источник мастер-данных: " + event.sourceSystem()
            );
        }

        String resolvedCorrelationId = resolveCorrelationId(correlationId);

        try (BaggageInScope ignored =
                     correlationIdProvider.setCorrelationId(resolvedCorrelationId)) {

            boolean firstProcessing;
            try {
                firstProcessing = masterDataEventProcessor.process(
                        event,
                        CONSUMER_NAME
                );
            } catch (RuntimeException exception) {
                metrics.masterDataEventProcessingFailed();
                throw exception;
            }

            if (!firstProcessing) {
                metrics.masterDataEventDuplicate();
                log.warn(
                        "Duplicate master data event skipped: eventId={}, consumerName={}",
                        event.eventId(),
                        CONSUMER_NAME
                );
                markReplayAsCompleted(replayId);
                return;
            }

            metrics.masterDataEventProcessed();

            log.info(
                    "Master data event processed: eventId={}, customerId={}, eventType={}, aggregateVersion={}, correlationId={}",
                    event.eventId(),
                    event.customerId(),
                    event.eventType(),
                    event.aggregateVersion(),
                    resolvedCorrelationId
            );

            markReplayAsCompleted(replayId);
        }
    }

    @DltHandler
    public void handleDlt(
            CustomerMasterDataEvent event,
            @Header(KafkaHeaders.EXCEPTION_MESSAGE) String exceptionMessage,
            @Header(name = "correlationId", required = false) String correlationId
    ) {
        String resolvedCorrelationId = resolveCorrelationId(correlationId);

        log.error(
                "Master data event moved to DLT: eventId={}, customerId={}, eventType={}, exception={}",
                event.eventId(),
                event.customerId(),
                event.eventType(),
                exceptionMessage
        );

        dltEventService.register(
                new DltEventRequest(event, exceptionMessage, resolvedCorrelationId)
        );
    }

    private void markReplayAsCompleted(String replayId) {
        if (replayId != null) {
            dltReplayTransactionService.markAsReplayed(UUID.fromString(replayId));
        }
    }

    private String resolveCorrelationId(String correlationId) {
        return correlationId != null
                && VALID_CORRELATION_ID.matcher(correlationId).matches()
                ? correlationId
                : UUID.randomUUID().toString();
    }
}