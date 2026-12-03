package ru.arman.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.arman.entity.CustomerSettings;

import java.util.Optional;
import java.util.UUID;

public interface CustomerSettingsRepository extends JpaRepository<CustomerSettings, UUID> {

    Optional<CustomerSettings> findByProfile_CustomerId(UUID customerId);
}
