package ru.arman.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.dto.request.CreateCustomerProfileRequest;
import ru.arman.dto.request.OutboxEventRequest;
import ru.arman.dto.request.UpdateCustomerProfileRequest;
import ru.arman.dto.response.CustomerProfileResponse;
import ru.arman.entity.CustomerProfile;
import ru.arman.entity.ProfileAudit;
import ru.arman.exception.CustomerProfileNotFoundException;
import ru.arman.exception.ProfileAlreadyExistsException;
import ru.arman.exception.ProfileNotFoundException;
import ru.arman.mapper.CustomerProfileMapper;
import ru.arman.metrics.CustomerProfileMetrics;
import ru.arman.messaging.event.ProfileCreatedEvent;
import ru.arman.messaging.event.ProfileUpdatedEvent;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;
import ru.arman.messaging.event.integration.CustomerMasterDataPayload;
import ru.arman.outbox.OutboxEventService;
import ru.arman.repository.CustomerProfileRepository;
import ru.arman.repository.ProfileAuditRepository;
import ru.arman.service.CustomerProfileService;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerProfileServiceImpl implements CustomerProfileService {
    private final CustomerProfileRepository customerProfileRepository;
    private final CustomerProfileMapper customerProfileMapper;
    private final ProfileAuditRepository profileAuditRepository;
    private final CorrelationIdProvider correlationIdProvider;
    private final OutboxEventService outboxEventService;
    private final CustomerProfileMetrics metrics;

    @Override
    @Transactional
    public CustomerProfileResponse createProfile(
            UUID customerId,
            CreateCustomerProfileRequest request) {
        if (customerProfileRepository.existsByCustomerId(customerId)) {
            throw new ProfileAlreadyExistsException(
                    "Профиль клиента уже существует: " + customerId
            );
        }

        CustomerProfile profile = customerProfileMapper.toEntity(customerId, request);

        CustomerProfile savedProfile = customerProfileRepository.save(profile);
        customerProfileRepository.flush();

        ProfileCreatedEvent event = new ProfileCreatedEvent(
                UUID.randomUUID(),
                savedProfile.getId(),
                savedProfile.getVersion(),
                Instant.now()
        );

        outboxEventService.save(new OutboxEventRequest(
                "CUSTOMER_PROFILE",
                event.profileId(),
                event.aggregateVersion(),
                event.eventType(),
                "profile-events",
                event.profileId().toString(),
                Map.of(
                        "eventId", event.eventId(),
                        "profileId", event.profileId(),
                        "aggregateVersion", event.aggregateVersion(),
                        "occurredAt", event.occurredAt()
                ),
                correlationIdProvider.getCurrentCorrelationId()
        ));

        metrics.profileCreated();
        return customerProfileMapper.toResponse(savedProfile);
    }

    @Override
    public CustomerProfileResponse getProfile(UUID customerId) {
        CustomerProfile profile = customerProfileRepository
                .findByCustomerIdAndIsActiveTrue(customerId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Профиль клиента не найден: " + customerId
                ));

        metrics.profileRead();
        return customerProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional
    public CustomerProfileResponse updateProfile(
            UUID customerId,
            UpdateCustomerProfileRequest request
    ) {
        CustomerProfile profile = customerProfileRepository
                .findByCustomerIdAndIsActiveTrue(customerId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Профиль клиента не найден: " + customerId
                ));

        Map<String, Object> changes = updatePersonalData(
                profile,
                request.firstName(),
                request.lastName(),
                request.middleName(),
                request.birthDate()
        );

        if (changes.isEmpty()) {
            return customerProfileMapper.toResponse(profile);
        }

        createProfileAudit(
                profile,
                changes,
                customerId.toString(),
                "API",
                correlationIdProvider.getCurrentCorrelationId()
        );

        customerProfileRepository.flush();

        ProfileUpdatedEvent event = new ProfileUpdatedEvent(
                UUID.randomUUID(),
                profile.getId(),
                profile.getVersion(),
                Instant.now(),
                Set.copyOf(changes.keySet())
        );

        outboxEventService.save(new OutboxEventRequest(
                "CUSTOMER_PROFILE",
                event.profileId(),
                event.aggregateVersion(),
                event.eventType(),
                "profile-events",
                event.profileId().toString(),
                Map.of(
                        "eventId", event.eventId(),
                        "profileId", event.profileId(),
                        "aggregateVersion", event.aggregateVersion(),
                        "occurredAt", event.occurredAt(),
                        "changedFields", event.changedFields()
                ),
                correlationIdProvider.getCurrentCorrelationId()
        ));

        metrics.profileUpdated();
        return customerProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional
    public void applyMasterDataUpdate(CustomerMasterDataEvent event) {
        String eventType = event.eventType();
        if (!Set.of("PROFILE_CREATED", "PROFILE_UPDATED", "PROFILE_DELETED").contains(eventType)) {
            throw new IllegalArgumentException(
                    "Неподдерживаемый тип события: " + eventType
            );
        }

        CustomerProfile profile = customerProfileRepository
                .findByCustomerId(event.customerId())
                .orElse(null);

        if (profile != null && event.aggregateVersion() <= profile.getMasterDataVersion()) {
            return;
        }

        if ("PROFILE_DELETED".equals(eventType)) {
            if (profile == null) {
                // PROFILE_DELETED может прийти раньше PROFILE_CREATED.
                // Отправляем событие в DLT, чтобы после появления профиля его можно было повторить.
                throw new CustomerProfileNotFoundException(event.customerId());
            }

            profile.setMasterDataVersion(event.aggregateVersion());
            if (profile.isActive()) {
                profile.setActive(false);
                createProfileAudit(
                        profile,
                        Map.of("isActive", Map.of("old", true, "new", false)),
                        event.sourceSystem(),
                        event.sourceSystem(),
                        correlationIdProvider.getCurrentCorrelationId(),
                        "DEACTIVATE"
                );
            }
            metrics.masterDataUpdateApplied();
            return;
        }

        CustomerMasterDataPayload payload = event.payload();
        if (payload == null) {
            throw new IllegalArgumentException(
                    "Для события " + eventType + " обязательна полезная нагрузка профиля"
            );
        }
        if (profile == null) {
            if (!"PROFILE_CREATED".equals(eventType)) {
                throw new CustomerProfileNotFoundException(event.customerId());
            }

            profile = new CustomerProfile();
            profile.setCustomerId(event.customerId());
            profile.setFirstName(payload.firstName());
            profile.setLastName(payload.lastName());
            profile.setMiddleName(payload.middleName());
            profile.setBirthDate(payload.birthDate());
            profile.setMasterDataVersion(event.aggregateVersion());
            profile.setActive(true);
            customerProfileRepository.save(profile);
            metrics.masterDataUpdateApplied();
            return;
        }

        // После PROFILE_DELETED персональные данные не обновляем.
        // Версию события фиксируем, чтобы не обрабатывать его повторно.
        // Восстановление профиля выполняется только через PROFILE_CREATED.
        if ("PROFILE_UPDATED".equals(eventType) && !profile.isActive()) {
            profile.setMasterDataVersion(event.aggregateVersion());
            metrics.masterDataUpdateApplied();
            return;
        }

        boolean wasActive = profile.isActive();
        Map<String, Object> changes = updatePersonalData(
                profile,
                payload.firstName(),
                payload.lastName(),
                payload.middleName(),
                payload.birthDate()
        );

        profile.setMasterDataVersion(event.aggregateVersion());

        if ("PROFILE_CREATED".equals(eventType) && !wasActive) {
            profile.setActive(true);
            addChange(changes, "isActive", false, true);
        }

        if (!changes.isEmpty()) {
            String operation = "PROFILE_CREATED".equals(eventType) && !wasActive
                    ? "REACTIVATE"
                    : "UPDATE";
            createProfileAudit(
                    profile,
                    changes,
                    event.sourceSystem(),
                    event.sourceSystem(),
                    correlationIdProvider.getCurrentCorrelationId(),
                    operation
            );
        }

        metrics.masterDataUpdateApplied();
    }

    private void addChange(
            Map<String, Object> changes,
            String field,
            Object oldValue,
            Object newValue
    ) {
        if (!java.util.Objects.equals(oldValue, newValue)) {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("old", oldValue);
            values.put("new", newValue);
            changes.put(field, values);
        }
    }

    private Map<String, Object> updatePersonalData(
            CustomerProfile profile,
            String firstName,
            String lastName,
            String middleName,
            LocalDate birthDate
    ) {
        Map<String, Object> changes = new LinkedHashMap<>();

        addChange(changes, "firstName", profile.getFirstName(), firstName);
        addChange(changes, "lastName", profile.getLastName(), lastName);
        addChange(changes, "middleName", profile.getMiddleName(), middleName);
        addChange(changes, "birthDate", profile.getBirthDate(), birthDate);

        if (!changes.isEmpty()) {
            profile.setFirstName(firstName);
            profile.setLastName(lastName);
            profile.setMiddleName(middleName);
            profile.setBirthDate(birthDate);
        }

        return changes;
    }

    private void createProfileAudit(
            CustomerProfile profile,
            Map<String, Object> changes,
            String changedBy,
            String source,
            String correlationId
    ) {
        createProfileAudit(profile, changes, changedBy, source, correlationId, "UPDATE");
    }

    private void createProfileAudit(
            CustomerProfile profile,
            Map<String, Object> changes,
            String changedBy,
            String source,
            String correlationId,
            String operation
    ) {
        ProfileAudit audit = new ProfileAudit();

        audit.setProfile(profile);
        audit.setEntityType("CUSTOMER_PROFILE");
        audit.setEntityId(profile.getId());
        audit.setOperation(operation);
        audit.setChangedBy(changedBy);
        audit.setSource(source);
        audit.setCorrelationId(correlationId);
        audit.setChanges(changes);

        profileAuditRepository.save(audit);
    }
}