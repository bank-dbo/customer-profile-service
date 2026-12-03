package ru.arman.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.arman.dto.request.CreateCustomerAddressRequest;
import ru.arman.dto.request.UpdateCustomerAddressRequest;
import ru.arman.dto.response.CustomerAddressResponse;
import ru.arman.security.CurrentCustomer;
import ru.arman.service.CustomerAddressService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles/me/addresses")
@RequiredArgsConstructor
public class CustomerAddressController {

    private final CustomerAddressService customerAddressService;
    private final CurrentCustomer currentCustomer;

    @PreAuthorize("hasAuthority('SCOPE_addresses.read')")
    @GetMapping
    public ResponseEntity<List<CustomerAddressResponse>> getAddresses(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity.ok(
                customerAddressService.getAddresses(customerId)
        );
    }

    @PreAuthorize("hasAuthority('SCOPE_addresses.write')")
    @PostMapping
    public ResponseEntity<CustomerAddressResponse> createAddress(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCustomerAddressRequest request
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(customerAddressService.createAddress(customerId, request));
    }

    @PreAuthorize("hasAuthority('SCOPE_addresses.write')")
    @PutMapping("/{addressId}")
    public ResponseEntity<CustomerAddressResponse> updateAddress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID addressId,
            @Valid @RequestBody UpdateCustomerAddressRequest request
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity.ok(
                customerAddressService.updateAddress(customerId, addressId, request)
        );
    }

    @PreAuthorize("hasAuthority('SCOPE_addresses.delete')")
    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID addressId
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        customerAddressService.deleteAddress(customerId, addressId);
        return ResponseEntity.noContent().build();
    }
}