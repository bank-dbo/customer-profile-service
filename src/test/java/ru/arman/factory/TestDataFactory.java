package ru.arman.factory;

import ru.arman.dto.request.CreateCustomerProfileRequest;
import ru.arman.dto.request.UpdateCustomerProfileRequest;
import ru.arman.dto.response.CustomerProfileResponse;
import ru.arman.dto.response.ProfileAuditResponse;
import ru.arman.entity.CustomerProfile;
import ru.arman.entity.ProfileAudit;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static UUID createCustomerId() {
        return UUID.randomUUID();
    }

    public static CreateCustomerProfileRequest createRequest() {
        return new CreateCustomerProfileRequest(
                "Иван",
                "Иванов",
                "Иванович",
                LocalDate.of(1995, 5, 15)
        );
    }

    public static UpdateCustomerProfileRequest createUpdateRequest() {
        return new UpdateCustomerProfileRequest(
                "Пётр",
                "Петров",
                "Петрович",
                LocalDate.of(1996, 6, 20)
        );
    }

    public static UpdateCustomerProfileRequest createUnchangedUpdateRequest() {
        return new UpdateCustomerProfileRequest(
                "Иван",
                "Иванов",
                "Иванович",
                LocalDate.of(1995, 5, 15)
        );
    }

    public static CustomerProfile createProfile() {
        CustomerProfile profile = new CustomerProfile();
        profile.setFirstName("Иван");
        profile.setLastName("Иванов");
        profile.setMiddleName("Иванович");
        profile.setBirthDate(LocalDate.of(1995, 5, 15));
        return profile;
    }

    public static CustomerProfileResponse createUpdatedExpectedResponse(UUID customerId) {
        return new CustomerProfileResponse(
                customerId,
                "Пётр",
                "Петров",
                "Петрович",
                LocalDate.of(1996, 6, 20)
        );
    }

    public static CustomerProfileResponse createExpectedResponse(UUID customerId) {
        return new CustomerProfileResponse(
                customerId,
                "Иван",
                "Иванов",
                "Иванович",
                LocalDate.of(1995, 5, 15)
        );
    }

    public static ProfileAudit createProfileAudit() {
        ProfileAudit audit = new ProfileAudit();
        audit.setEntityType("CUSTOMER_PROFILE");
        audit.setOperation("UPDATE");
        audit.setChangedBy("11111111-1111-1111-1111-111111111111");
        audit.setSource("API");
        audit.setCreatedAt(Instant.parse("2026-11-17T10:00:00Z"));
        audit.setChanges(Map.of(
                "firstName",
                Map.of("old", "Иван", "new", "Пётр")
        ));
        return audit;
    }

    public static ProfileAuditResponse createProfileAuditResponse(ProfileAudit audit) {
        return new ProfileAuditResponse(
                audit.getId(),
                audit.getEntityType(),
                audit.getEntityId(),
                audit.getOperation(),
                audit.getChangedBy(),
                audit.getSource(),
                audit.getCorrelationId(),
                audit.getChanges(),
                audit.getCreatedAt()
        );
    }
}