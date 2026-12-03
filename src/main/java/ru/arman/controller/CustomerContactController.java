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
import ru.arman.dto.request.CreateContactChangeRequest;
import ru.arman.dto.request.CreateCustomerContactRequest;
import ru.arman.dto.request.UpdateCustomerContactRequest;
import ru.arman.dto.request.VerifyContactChangeRequest;
import ru.arman.dto.response.ContactChangeRequestResponse;
import ru.arman.dto.response.CustomerContactResponse;
import ru.arman.security.CurrentCustomer;
import ru.arman.service.ContactChangeRequestService;
import ru.arman.service.CustomerContactService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles/me/contacts")
@RequiredArgsConstructor
public class CustomerContactController {
    private final CustomerContactService customerContactService;
    private final ContactChangeRequestService contactChangeRequestService;
    private final CurrentCustomer currentCustomer;

    @PreAuthorize("hasAuthority('SCOPE_contacts.read')")
    @GetMapping
    public ResponseEntity<List<CustomerContactResponse>> getContacts(
            @AuthenticationPrincipal Jwt jwt
            ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity.ok(
                customerContactService.getContacts(customerId)
        );
    }

    @PreAuthorize("hasAuthority('SCOPE_contacts.write')")
    @PostMapping
    public ResponseEntity<CustomerContactResponse> createContact(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCustomerContactRequest request
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);
        CustomerContactResponse response =
                customerContactService.createContact(customerId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PreAuthorize("hasAuthority('SCOPE_contacts.write')")
    @PutMapping("/{contactId}")
    public ResponseEntity<CustomerContactResponse> updateContact(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID contactId,
            @Valid @RequestBody UpdateCustomerContactRequest request
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity.ok(
                customerContactService.updateContact(customerId, contactId, request)
        );
    }

    @PreAuthorize("hasAuthority('SCOPE_contacts.write')")
    @PostMapping("/{contactId}/change-requests")
    public ResponseEntity<ContactChangeRequestResponse> createChangeRequest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID contactId,
            @Valid @RequestBody CreateContactChangeRequest request
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(contactChangeRequestService.createChangeRequest(
                        customerId,
                        contactId,
                        request
                ));
    }

    @PreAuthorize("hasAuthority('SCOPE_contacts.verify')")
    @PostMapping("/change-requests/{requestId}/verify")
    public ResponseEntity<ContactChangeRequestResponse> verifyChangeRequest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId,
            @Valid @RequestBody VerifyContactChangeRequest request
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        ContactChangeRequestResponse response =
                contactChangeRequestService.verifyChangeRequest(
                        customerId,
                        requestId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAuthority('SCOPE_contacts.verify')")
    @PostMapping("/change-requests/{requestId}/resend-otp")
    public ResponseEntity<ContactChangeRequestResponse> resendOtp(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        return ResponseEntity.ok(
                contactChangeRequestService.resendOtp(customerId, requestId)
        );
    }

    @PreAuthorize("hasAuthority('SCOPE_contacts.delete')")
    @DeleteMapping("/{contactId}")
    public ResponseEntity<Void> deleteContact(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID contactId
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);

        customerContactService.deleteContact(customerId, contactId);

        return ResponseEntity.noContent().build();
    }
}