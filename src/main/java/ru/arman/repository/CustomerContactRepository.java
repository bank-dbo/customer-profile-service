package ru.arman.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.arman.entity.ContactType;
import ru.arman.entity.CustomerContact;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerContactRepository extends JpaRepository<CustomerContact, UUID> {
    Optional<CustomerContact> findByIdAndProfile_CustomerIdAndDeletedAtIsNull(
            UUID id,
            UUID customerId
    );

    List<CustomerContact> findAllByProfile_CustomerIdAndDeletedAtIsNull(
            UUID customerId
    );

    Optional<CustomerContact> findByProfile_CustomerIdAndContactTypeAndIsPrimaryTrueAndDeletedAtIsNull(
            UUID customerId,
            ContactType contactType
    );
}
