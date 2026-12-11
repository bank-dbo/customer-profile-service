package ru.arman.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.dto.request.CreateCustomerContactRequest;
import ru.arman.dto.request.UpdateCustomerContactRequest;
import ru.arman.dto.response.CustomerContactResponse;
import ru.arman.entity.CustomerContact;
import ru.arman.entity.CustomerProfile;
import ru.arman.exception.CustomerContactNotFoundException;
import ru.arman.exception.ProfileNotFoundException;
import ru.arman.mapper.CustomerContactMapper;
import ru.arman.metrics.CustomerProfileMetrics;
import ru.arman.repository.CustomerContactRepository;
import ru.arman.repository.CustomerProfileRepository;
import ru.arman.service.CustomerContactService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerContactServiceImpl implements CustomerContactService {
    private final CustomerProfileRepository customerProfileRepository;
    private final CustomerContactRepository customerContactRepository;
    private final CustomerContactMapper customerContactMapper;
    private final CustomerProfileMetrics metrics;

    @Override
    @Transactional
    public CustomerContactResponse createContact(UUID customerId, CreateCustomerContactRequest request) {
        ensureActiveProfile(customerId);
        CustomerProfile profile = customerProfileRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Профиль клиента не найден: " + customerId
                ));

        CustomerContact contact = customerContactMapper.toEntity(profile, request);

        if (Boolean.TRUE.equals(request.isPrimary())) {
            customerContactRepository
                    .findByProfile_CustomerIdAndContactTypeAndIsPrimaryTrueAndDeletedAtIsNull(
                            customerId,
                            request.contactType()
                    )
                    .ifPresent(existing -> existing.setIsPrimary(false));

            customerContactRepository.flush();
        }

        CustomerContact savedContact = customerContactRepository.save(contact);

        metrics.contactCreated();
        return customerContactMapper.toResponse(savedContact);
    }

    @Override
    public List<CustomerContactResponse> getContacts(UUID customerId) {
        ensureActiveProfile(customerId);
        List<CustomerContactResponse> contacts = customerContactRepository
                .findAllByProfile_CustomerIdAndDeletedAtIsNull(customerId)
                .stream()
                .map(customerContactMapper::toResponse)
                .toList();
        metrics.contactsRead();
        return contacts;
    }


    @Override
    @Transactional
    public CustomerContactResponse updateContact(
            UUID customerId,
            UUID contactId,
            UpdateCustomerContactRequest request
    ) {
        ensureActiveProfile(customerId);
        CustomerContact contact = customerContactRepository
                .findByIdAndProfile_CustomerIdAndDeletedAtIsNull(contactId, customerId)
                .orElseThrow(() -> new CustomerContactNotFoundException(
                        "Контакт не найден: " + contactId
                ));

        if (Boolean.TRUE.equals(request.isPrimary())) {
            customerContactRepository
                    .findByProfile_CustomerIdAndContactTypeAndIsPrimaryTrueAndDeletedAtIsNull(
                            customerId,
                            contact.getContactType()
                    )
                    .filter(existing -> !existing.getId().equals(contactId))
                    .ifPresent(existing -> {
                        existing.setIsPrimary(false);
                        customerContactRepository.flush();
                    });
        }

        contact.setIsPrimary(Boolean.TRUE.equals(request.isPrimary()));

        CustomerContact savedContact = customerContactRepository.save(contact);

        metrics.contactUpdated();
        return customerContactMapper.toResponse(savedContact);
    }


    @Override
    @Transactional
    public void deleteContact(UUID customerId, UUID contactId) {
        ensureActiveProfile(customerId);
        CustomerContact contact = customerContactRepository
                .findByIdAndProfile_CustomerIdAndDeletedAtIsNull(contactId, customerId)
                .orElseThrow(() -> new CustomerContactNotFoundException(
                        "Контакт не найден: " + contactId
                ));

        contact.setDeletedAt(Instant.now());
        contact.setIsPrimary(false);
        metrics.contactDeleted();
    }
    private void ensureActiveProfile(UUID customerId) {
        customerProfileRepository.findByCustomerIdAndIsActiveTrue(customerId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Активный профиль клиента не найден: " + customerId
                ));
    }

}
