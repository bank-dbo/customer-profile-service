package ru.arman.service;

import ru.arman.dto.request.CreateCustomerProfileRequest;
import ru.arman.dto.request.UpdateCustomerProfileRequest;
import ru.arman.dto.response.CustomerProfileResponse;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;

import java.util.UUID;

public interface CustomerProfileService {
    CustomerProfileResponse createProfile(
            UUID customerId,
            CreateCustomerProfileRequest request
    );

    CustomerProfileResponse getProfile(UUID customerId);

    CustomerProfileResponse updateProfile(
            UUID customerId,
            UpdateCustomerProfileRequest request
    );

    void applyMasterDataUpdate(CustomerMasterDataEvent event);
}
