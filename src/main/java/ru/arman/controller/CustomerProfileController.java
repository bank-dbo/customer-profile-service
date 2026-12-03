package ru.arman.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.arman.dto.request.CreateCustomerProfileRequest;
import ru.arman.dto.request.UpdateCustomerProfileRequest;
import ru.arman.dto.response.CustomerProfileResponse;
import ru.arman.security.CurrentCustomer;
import ru.arman.service.CustomerProfileService;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles")
@RequiredArgsConstructor
public class CustomerProfileController {
    private final CustomerProfileService customerProfileService;
    private final CurrentCustomer currentCustomer;

    @PreAuthorize("hasAuthority('SCOPE_profile.write')")
    @PostMapping
    public ResponseEntity<CustomerProfileResponse> createProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCustomerProfileRequest request
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        CustomerProfileResponse response =
                customerProfileService.createProfile(customerId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PreAuthorize("hasAuthority('SCOPE_profile.read')")
    @GetMapping("/me")
    public ResponseEntity<CustomerProfileResponse> getProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity.ok(
                customerProfileService.getProfile(customerId)
        );
    }

    @PreAuthorize("hasAuthority('SCOPE_profile.write')")
    @PutMapping("/me")
    public ResponseEntity<CustomerProfileResponse> updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateCustomerProfileRequest request
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity.ok(
                customerProfileService.updateProfile(customerId, request)
        );
    }
}