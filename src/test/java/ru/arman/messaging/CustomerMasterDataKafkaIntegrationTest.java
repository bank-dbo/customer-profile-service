package ru.arman.messaging;

import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.ActiveProfiles;
import ru.arman.config.TestcontainersConfiguration;
import ru.arman.dto.request.CreateCustomerProfileRequest;
import ru.arman.dto.request.OutboxEventRequest;
import ru.arman.entity.CustomerProfile;
import ru.arman.entity.OutboxEvent;
import ru.arman.entity.OutboxStatus;
import ru.arman.messaging.event.ProfileCreatedEvent;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;
import ru.arman.messaging.event.integration.CustomerMasterDataPayload;
import ru.arman.outbox.OutboxEventService;
import ru.arman.outbox.OutboxStateService;
import ru.arman.outbox.OutboxWorker;
import ru.arman.repository.CustomerProfileRepository;
import ru.arman.repository.OutboxEventRepository;
import ru.arman.service.CustomerProfileService;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Slf4j
@SpringBootTest(properties = {
        "spring.task.scheduling.enabled=false",
        "outbox.worker.initial-delay=3600000"
        })
@Import(TestcontainersConfiguration.class)
@Execution(ExecutionMode.SAME_THREAD)
@ActiveProfiles("test")
class CustomerMasterDataKafkaIntegrationTest {
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private CustomerProfileRepository customerProfileRepository;
    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired
    private CustomerProfileService profileService;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private OutboxWorker outboxWorker;
    @Autowired
    private KafkaConnectionDetails kafkaConnectionDetails;
    @Autowired
    private OutboxEventService outboxEventService;
    @Autowired
    EntityManager entityManager;
    @Autowired
    private OutboxStateService outboxStateService;

    @AfterEach
    void cleanOutbox() {
        outboxEventRepository.deleteAllInBatch();
    }

    @Test
    void shouldProcessCustomerMasterDataEvent() throws Exception {
        UUID customerId = UUID.randomUUID();

        createProfile(customerId);

        CustomerMasterDataEvent event = createEvent(customerId);
        SendResult<String, Object> result = kafkaTemplate.send(
                "customer-master-events",
                customerId.toString(),
                event
        ).get(10, TimeUnit.SECONDS);

        await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    CustomerProfile updatedProfile = customerProfileRepository
                            .findByCustomerId(customerId)
                            .orElseThrow();

                    assertThat(updatedProfile.getFirstName()).isEqualTo("Иван");
                    assertThat(updatedProfile.getLastName()).isEqualTo("Иванов");
                    assertThat(updatedProfile.getMiddleName()).isEqualTo("Иванович");
                    assertThat(updatedProfile.getBirthDate())
                            .isEqualTo(LocalDate.of(1990, 5, 15));
                    assertThat(updatedProfile.getMasterDataVersion()).isEqualTo(1L);
                });
    }

    @Test
    void shouldPublishOutboxEventAndMarkItAsSent() {
        UUID customerId = UUID.randomUUID();

        CreateCustomerProfileRequest request = new CreateCustomerProfileRequest(
                "Арман",
                "Нургалиев",
                "Тест",
                LocalDate.of(1995, 5, 15)
        );

        profileService.createProfile(customerId, request);

        OutboxEvent event = outboxEventRepository
                .findAllByAggregateIdOrderByCreatedAtDesc(
                        // aggregateId — это profileId, а не customerId
                        customerProfileRepository.findByCustomerId(customerId)
                                .orElseThrow()
                                .getId()
                )
                .getFirst();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.NEW);

        outboxWorker.processBatch();

        try (Consumer<String, String> consumer = createProfileEventConsumer()) {
            consumer.subscribe(List.of("profile-events"));

            ConsumerRecord<String, String> record = await()
                    .atMost(10, TimeUnit.SECONDS)
                    .until(() -> {
                        ConsumerRecords<String, String> records =
                                consumer.poll(Duration.ofMillis(500));

                        return records.isEmpty()
                                ? null
                                : records.iterator().next();
                    }, Objects::nonNull);

            ProfileCreatedEvent publishedEvent = objectMapper.readValue(
                    record.value(),
                    ProfileCreatedEvent.class
            );

            assertThat(publishedEvent.profileId())
                    .isEqualTo(event.getAggregateId());

            assertThat(publishedEvent.aggregateVersion())
                    .isEqualTo(event.getAggregateVersion());

            assertThat(record.key())
                    .isEqualTo(event.getEventKey());
        }

        await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    OutboxEvent publishedEvent = outboxEventRepository
                            .findById(event.getId())
                            .orElseThrow();

                    assertThat(publishedEvent.getStatus())
                            .isEqualTo(OutboxStatus.SENT);

                    assertThat(publishedEvent.getPublishedAt())
                            .isNotNull();
                });
    }

    @Test
    void shouldScheduleRetryWhenPublishingFails() {
        UUID aggregateId = UUID.randomUUID();

        UUID eventId = outboxEventService.save(
                new OutboxEventRequest(
                        "CUSTOMER_PROFILE",
                        aggregateId,
                        1L,
                        "UNSUPPORTED_EVENT",
                        "profile-events",
                        aggregateId.toString(),
                        Map.of("eventId", UUID.randomUUID()),
                        "test-correlation-id"
                )
        );

        outboxWorker.processBatch();

        OutboxEvent event = outboxEventRepository.findById(eventId)
                .orElseThrow();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.NEW);
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getLastError()).contains("Unsupported event type");
        assertThat(event.getNextAttemptAt()).isAfter(Instant.now());
        assertThat(event.getLockOwner()).isNull();
        assertThat(event.getLockedAt()).isNull();
    }

    @Test
    void shouldMarkOutboxEventAsFailedAfterMaxAttempts() {
        UUID aggregateId = UUID.randomUUID();

        UUID eventId = outboxEventService.save(
                new OutboxEventRequest(
                        "CUSTOMER_PROFILE",
                        aggregateId,
                        1L,
                        "UNSUPPORTED_EVENT",
                        "profile-events",
                        aggregateId.toString(),
                        Map.of("eventId", UUID.randomUUID()),
                        "test-correlation-id"
                )
        );

        for (int attempt = 1; attempt <= 5; attempt++) {
            outboxWorker.processBatch();

            OutboxEvent event = outboxEventRepository.findById(eventId)
                    .orElseThrow();

            assertThat(event.getAttempts()).isEqualTo(attempt);

            if (attempt < 5) {
                assertThat(event.getStatus()).isEqualTo(OutboxStatus.NEW);

                outboxEventRepository.updateNextAttemptAt(
                        eventId,
                        Instant.now().minusSeconds(1)
                );

                OutboxEvent updatedEvent = outboxEventRepository.findById(eventId)
                        .orElseThrow();
            }
        }

        entityManager.clear();

        OutboxEvent event = outboxEventRepository.findById(eventId)
                .orElseThrow();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(event.getAttempts()).isEqualTo(5);
        assertThat(event.getLockOwner()).isNull();
        assertThat(event.getLockedAt()).isNull();
    }

    @Test
    void shouldRecoverStaleProcessingEvent() {
        UUID aggregateId = UUID.randomUUID();

        UUID eventId = outboxEventService.save(
                new OutboxEventRequest(
                        "CUSTOMER_PROFILE",
                        aggregateId,
                        1L,
                        "UNSUPPORTED_EVENT",
                        "profile-events",
                        aggregateId.toString(),
                        Map.of("eventId", UUID.randomUUID()),
                        "test-correlation-id"
                )
        );

        OutboxEvent event = outboxEventRepository.findById(eventId)
                .orElseThrow();

        event.setStatus(OutboxStatus.PROCESSING);
        event.setLockedAt(Instant.now().minusSeconds(240));
        event.setLockOwner("test-worker");

        outboxEventRepository.save(event);

        int recovered = outboxStateService.recoverStaleProcessing(
                Instant.now().minusSeconds(180)
        );

        entityManager.clear();

        OutboxEvent recoveredEvent = outboxEventRepository.findById(eventId)
                .orElseThrow();

        assertThat(recovered).isEqualTo(1);
        assertThat(recoveredEvent.getStatus()).isEqualTo(OutboxStatus.NEW);
        assertThat(recoveredEvent.getLockedAt()).isNull();
        assertThat(recoveredEvent.getLockOwner()).isNull();
        assertThat(recoveredEvent.getNextAttemptAt()).isBeforeOrEqualTo(Instant.now());
        assertThat(recoveredEvent.getLastError())
                .isEqualTo("Recovered after worker interruption");
        assertThat(recoveredEvent.getAttempts()).isZero();
    }

    @Test
    void shouldContinueProcessingBatchWhenOneEventFails() {
        UUID firstAggregateId = UUID.randomUUID();
        UUID firstEventId = UUID.randomUUID();

        // Событие с неподдерживаемым типом
        outboxEventService.save(
                new OutboxEventRequest(
                        "CUSTOMER_PROFILE",
                        firstAggregateId,
                        1L,
                        "UNSUPPORTED_EVENT",
                        "profile-events",
                        firstAggregateId.toString(),
                        Map.of("eventId", firstEventId),
                        "test-correlation-id"
                ),
                firstEventId
        );

        UUID secondAggregateId = UUID.randomUUID();
        UUID secondEventId = UUID.randomUUID();

        // Корректное событие PROFILE_CREATED
        Map<String, Object> payload = Map.of(
                "eventId", secondEventId,
                "profileId", secondAggregateId,
                "aggregateVersion", 1L,
                "occurredAt", Instant.now().toString()
        );

        outboxEventService.save(
                new OutboxEventRequest(
                        "CUSTOMER_PROFILE",
                        secondAggregateId,
                        1L,
                        "PROFILE_CREATED",
                        "profile-events",
                        secondAggregateId.toString(),
                        payload,
                        "test-correlation-id"
                ),
                secondEventId
        );

        // Обрабатываем batch
        outboxWorker.processBatch();

        entityManager.clear();

        OutboxEvent failedEvent = outboxEventRepository.findById(firstEventId)
                .orElseThrow();

        OutboxEvent sentEvent = outboxEventRepository.findById(secondEventId)
                .orElseThrow();

        // Первое событие не опубликовано
        assertThat(failedEvent.getStatus()).isEqualTo(OutboxStatus.NEW);
        assertThat(failedEvent.getAttempts()).isEqualTo(1);
        assertThat(failedEvent.getLastError())
                .contains("Unsupported event type");
        assertThat(failedEvent.getLockOwner()).isNull();
        assertThat(failedEvent.getLockedAt()).isNull();

        // Второе событие успешно опубликовано
        assertThat(sentEvent.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(sentEvent.getPublishedAt()).isNotNull();
        assertThat(sentEvent.getAttempts()).isZero();
        assertThat(sentEvent.getLockOwner()).isNull();
        assertThat(sentEvent.getLockedAt()).isNull();
    }

    private CustomerMasterDataEvent createEvent(UUID customerId) {
        return new CustomerMasterDataEvent(
                UUID.randomUUID(),
                "CUSTOMER_DATA_UPDATED",
                customerId,
                1L,
                "ABS",
                Instant.now(),
                new CustomerMasterDataPayload(
                        "Иван",
                        "Иванов",
                        "Иванович",
                        LocalDate.of(1990, 5, 15)
                )
        );
    }

    private void createProfile(UUID customerId) {
        CustomerProfile profile = new CustomerProfile();

        profile.setCustomerId(customerId);
        profile.setFirstName("СтароеИмя");
        profile.setLastName("Старов");
        profile.setMiddleName("Старович");
        profile.setBirthDate(LocalDate.of(1985, 1, 10));
        profile.setMasterDataVersion(0L);

        customerProfileRepository.save(profile);
    }

    private Consumer<String, String> createProfileEventConsumer() {
        Map<String, Object> properties = new HashMap<>();

        properties.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafkaConnectionDetails.getBootstrapServers()
        );
        properties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                UUID.randomUUID().toString()
        );
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

        return new KafkaConsumer<>(
                properties,
                new StringDeserializer(),
                new StringDeserializer()
        );
    }
}