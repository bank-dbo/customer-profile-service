package ru.arman.service;

import ru.arman.dto.request.CreateCustomerAddressRequest;
import ru.arman.dto.request.UpdateCustomerAddressRequest;
import ru.arman.dto.response.CustomerAddressResponse;

import java.util.List;
import java.util.UUID;

public interface CustomerAddressService {

    CustomerAddressResponse createAddress(
            UUID customerId,
            CreateCustomerAddressRequest request
    );

    List<CustomerAddressResponse> getAddresses(UUID customerId);

    CustomerAddressResponse updateAddress(
            UUID customerId,
            UUID addressId,
            UpdateCustomerAddressRequest request
    );

    void deleteAddress(UUID customerId, UUID addressId);
}