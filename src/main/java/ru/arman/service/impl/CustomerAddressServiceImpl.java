package ru.arman.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.dto.request.CreateCustomerAddressRequest;
import ru.arman.dto.request.UpdateCustomerAddressRequest;
import ru.arman.dto.response.CustomerAddressResponse;
import ru.arman.entity.CustomerAddress;
import ru.arman.entity.CustomerProfile;
import ru.arman.exception.CustomerAddressNotFoundException;
import ru.arman.exception.ProfileNotFoundException;
import ru.arman.mapper.CustomerAddressMapper;
import ru.arman.metrics.CustomerProfileMetrics;
import ru.arman.repository.CustomerAddressRepository;
import ru.arman.repository.CustomerProfileRepository;
import ru.arman.service.CustomerAddressService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerAddressServiceImpl implements CustomerAddressService {
    private final CustomerProfileRepository customerProfileRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final CustomerAddressMapper customerAddressMapper;
    private final CustomerProfileMetrics metrics;

    @Override
    @Transactional
    public CustomerAddressResponse createAddress(
            UUID customerId,
            CreateCustomerAddressRequest request
    ) {
        ensureActiveProfile(customerId);
        CustomerProfile profile = customerProfileRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Профиль клиента не найден: " + customerId
                ));

        CustomerAddress address = customerAddressMapper.toEntity(profile, request);

        if (Boolean.TRUE.equals(request.isPrimary())) {
            customerAddressRepository
                    .findByProfile_CustomerIdAndAddressTypeAndIsPrimaryTrueAndDeletedAtIsNull(
                            customerId,
                            request.addressType()
                    )
                    .ifPresent(existing -> existing.setPrimary(false));

            customerAddressRepository.flush();
        }

        CustomerAddress savedAddress = customerAddressRepository.save(address);

        metrics.addressCreated();
        return customerAddressMapper.toResponse(savedAddress);
    }

    @Override
    public List<CustomerAddressResponse> getAddresses(UUID customerId) {
        ensureActiveProfile(customerId);
        List<CustomerAddressResponse> addresses = customerAddressRepository.findAllByProfile_CustomerIdAndDeletedAtIsNull(customerId)
                .stream()
                .map(customerAddressMapper::toResponse)
                .toList();
        metrics.addressesRead();
        return addresses;
    }

    @Override
    @Transactional
    public CustomerAddressResponse updateAddress(
            UUID customerId,
            UUID addressId,
            UpdateCustomerAddressRequest request
    ) {
        ensureActiveProfile(customerId);
        CustomerAddress address = customerAddressRepository
                .findByIdAndProfile_CustomerIdAndDeletedAtIsNull(addressId, customerId)
                .orElseThrow(() -> new CustomerAddressNotFoundException(
                        "Адрес не найден: " + addressId
                ));

        if (Boolean.TRUE.equals(request.isPrimary())) {
            customerAddressRepository
                    .findByProfile_CustomerIdAndAddressTypeAndIsPrimaryTrueAndDeletedAtIsNull(
                            customerId,
                            request.addressType()
                    )
                    .filter(existing -> !existing.getId().equals(addressId))
                    .ifPresent(existing -> {
                        existing.setPrimary(false);
                        customerAddressRepository.flush();
                    });
        }

        address.setAddressType(request.addressType());
        address.setCountry(request.country());
        address.setRegion(request.region());
        address.setCity(request.city());
        address.setStreet(request.street());
        address.setHouse(request.house());
        address.setBuilding(request.building());
        address.setApartment(request.apartment());
        address.setPostalCode(request.postalCode());
        address.setPrimary(Boolean.TRUE.equals(request.isPrimary()));

        CustomerAddress savedAddress = customerAddressRepository.save(address);

        metrics.addressUpdated();
        return customerAddressMapper.toResponse(savedAddress);
    }

    @Override
    @Transactional
    public void deleteAddress(UUID customerId, UUID addressId) {
        ensureActiveProfile(customerId);
        CustomerAddress address = customerAddressRepository
                .findByIdAndProfile_CustomerIdAndDeletedAtIsNull(addressId, customerId)
                .orElseThrow(() -> new CustomerAddressNotFoundException(
                        "Адрес не найден: " + addressId
                ));

        address.setDeletedAt(Instant.now());
        address.setPrimary(false);
        metrics.addressDeleted();
    }
    private void ensureActiveProfile(UUID customerId) {
        customerProfileRepository.findByCustomerIdAndIsActiveTrue(customerId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Активный профиль клиента не найден: " + customerId
                ));
    }

}
