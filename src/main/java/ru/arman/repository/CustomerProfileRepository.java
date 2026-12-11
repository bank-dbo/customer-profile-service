package ru.arman.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.arman.entity.CustomerProfile;

import java.util.Optional;
import java.util.UUID;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, UUID> {
    Optional<CustomerProfile> findByCustomerId(UUID customerId);

    Optional<CustomerProfile> findByCustomerIdAndIsActiveTrue(UUID customerId);

    boolean existsByCustomerId(UUID customerId);
}
