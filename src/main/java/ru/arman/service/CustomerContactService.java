package ru.arman.service;

import ru.arman.dto.request.CreateCustomerContactRequest;
import ru.arman.dto.request.UpdateCustomerContactRequest;
import ru.arman.dto.response.CustomerContactResponse;

import java.util.List;
import java.util.UUID;

public interface CustomerContactService {
    CustomerContactResponse createContact(
            UUID customerId,
            CreateCustomerContactRequest request
    );

    List<CustomerContactResponse> getContacts(UUID customerId);

    CustomerContactResponse updateContact(
            UUID customerId,
            UUID contactId,
            UpdateCustomerContactRequest request
    );

    void deleteContact(UUID customerId, UUID contactId);
}
