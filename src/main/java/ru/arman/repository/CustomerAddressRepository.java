package ru.arman.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.arman.entity.AddressType;
import ru.arman.entity.CustomerAddress;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, UUID> {
    List<CustomerAddress> findAllByProfile_CustomerIdAndDeletedAtIsNull(
            UUID customerId
    );

    Optional<CustomerAddress> findByIdAndProfile_CustomerIdAndDeletedAtIsNull(
            UUID id,
            UUID customerId
    );

    Optional<CustomerAddress> findByProfile_CustomerIdAndAddressTypeAndIsPrimaryTrueAndDeletedAtIsNull(
            UUID customerId,
            AddressType addressType
    );
}
