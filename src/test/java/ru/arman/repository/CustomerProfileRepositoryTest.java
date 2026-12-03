package ru.arman.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import ru.arman.config.TestcontainersConfiguration;
import ru.arman.entity.CustomerProfile;
import ru.arman.entity.ProfileAudit;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static ru.arman.factory.TestDataFactory.createCustomerId;
import static ru.arman.factory.TestDataFactory.createProfile;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class CustomerProfileRepositoryTest {

    @Autowired
    private CustomerProfileRepository customerProfileRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void save_shouldPersistProfile() {
        // Arrange

        UUID customerId = createCustomerId();
        CustomerProfile profile = createProfile();
        profile.setCustomerId(customerId);

        // Act
        CustomerProfile saved = customerProfileRepository.saveAndFlush(profile);

        // Assert
        assertNotNull(saved.getId());
        assertEquals(customerId, saved.getCustomerId());
        assertEquals("Иван", saved.getFirstName());
        assertEquals("Иванов", saved.getLastName());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
    }

    @Test
    void findByCustomerId_shouldReturnProfile() {
        UUID customerId = UUID.randomUUID();

        CustomerProfile profile = new CustomerProfile();
        profile.setCustomerId(customerId);
        profile.setFirstName("Иван");
        profile.setLastName("Иванов");
        profile.setMiddleName("Иванович");

        customerProfileRepository.saveAndFlush(profile);

        var found = customerProfileRepository.findByCustomerId(customerId);

        assertTrue(found.isPresent());
        assertEquals("Иван", found.get().getFirstName());
        assertEquals(customerId, found.get().getCustomerId());
    }

    @Test
    void findByCustomerId_shouldReturnEmptyWhenProfileNotFound() {
        UUID customerId = UUID.randomUUID();

        var found = customerProfileRepository.findByCustomerId(customerId);

        assertTrue(found.isEmpty());
    }

    @Test
    void save_shouldFailWhenCustomerIdAlreadyExists() {
        UUID customerId = UUID.randomUUID();

        CustomerProfile first = new CustomerProfile();
        first.setCustomerId(customerId);
        first.setFirstName("Иван");
        first.setLastName("Иванов");

        customerProfileRepository.saveAndFlush(first);

        CustomerProfile second = new CustomerProfile();
        second.setCustomerId(customerId);
        second.setFirstName("Петр");
        second.setLastName("Петров");

        assertThrows(
                DataIntegrityViolationException.class,
                () -> customerProfileRepository.saveAndFlush(second)
        );
    }

    @Test
    void save_shouldUpdateExistingProfile() {
        UUID customerId = UUID.randomUUID();

        CustomerProfile profile = new CustomerProfile();
        profile.setCustomerId(customerId);
        profile.setFirstName("Иван");
        profile.setLastName("Иванов");

        CustomerProfile saved = customerProfileRepository.saveAndFlush(profile);

        saved.setFirstName("Петр");

        customerProfileRepository.saveAndFlush(saved);

        var updated = customerProfileRepository.findByCustomerId(customerId);

        assertTrue(updated.isPresent());
        assertEquals("Петр", updated.get().getFirstName());
        assertEquals(saved.getId(), updated.get().getId());
    }

    @Test
    void save_shouldIncrementVersionWhenProfileUpdated() {
        UUID customerId = UUID.randomUUID();

        CustomerProfile profile = new CustomerProfile();
        profile.setCustomerId(customerId);
        profile.setFirstName("Иван");
        profile.setLastName("Иванов");

        CustomerProfile saved = customerProfileRepository.saveAndFlush(profile);

        Long initialVersion = saved.getVersion();

        saved.setFirstName("Петр");

        CustomerProfile updated = customerProfileRepository.saveAndFlush(saved);

        assertEquals(initialVersion + 1, updated.getVersion());
    }

    @Test
    void save_shouldNotIncrementVersionWhenProfileNotChanged() {
        UUID customerId = UUID.randomUUID();

        CustomerProfile profile = new CustomerProfile();
        profile.setCustomerId(customerId);
        profile.setFirstName("Иван");
        profile.setLastName("Иванов");

        CustomerProfile saved = customerProfileRepository.saveAndFlush(profile);

        Long initialVersion = saved.getVersion();

        customerProfileRepository.flush();

        assertEquals(initialVersion, saved.getVersion());
    }

    @Test
    void save_shouldPersistProfileAudit() {
        // Arrange: создаём профиль
        UUID customerId = UUID.randomUUID();

        CustomerProfile profile = new CustomerProfile();
        profile.setCustomerId(customerId);
        profile.setFirstName("Иван");
        profile.setLastName("Иванов");

        CustomerProfile savedProfile =
                customerProfileRepository.saveAndFlush(profile);

        // Arrange: создаём запись аудита
        ProfileAudit audit = new ProfileAudit();
        audit.setProfile(savedProfile);
        audit.setEntityType("CUSTOMER_PROFILE");
        audit.setEntityId(savedProfile.getId());
        audit.setOperation("UPDATE");
        audit.setChangedBy(customerId.toString());
        audit.setSource("API");
        audit.setCorrelationId(UUID.randomUUID().toString());

        audit.setChanges(Map.of(
                "firstName",
                Map.of(
                        "old", "Иван",
                        "new", "Петр"
                )
        ));

        // Act: сохраняем аудит
        entityManager.persist(audit);
        entityManager.flush();

        UUID auditId = audit.getId();

        // Очищаем persistence context
        entityManager.clear();

        // Загружаем аудит заново из PostgreSQL
        ProfileAudit found = entityManager.find(
                ProfileAudit.class,
                auditId
        );

        // Assert: проверяем результат
        assertNotNull(found);
        assertNotNull(found.getCreatedAt());

        assertEquals("CUSTOMER_PROFILE", found.getEntityType());
        assertEquals("UPDATE", found.getOperation());
        assertEquals(customerId.toString(), found.getChangedBy());
        assertEquals("API", found.getSource());

        assertEquals(
                "Петр",
                ((Map<?, ?>) found.getChanges().get("firstName")).get("new")
        );

        assertEquals(
                "Иван",
                ((Map<?, ?>) found.getChanges().get("firstName")).get("old")
        );

        assertEquals(
                savedProfile.getId(),
                found.getProfile().getId()
        );
    }
}