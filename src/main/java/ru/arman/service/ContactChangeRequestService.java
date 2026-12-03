package ru.arman.service;

import ru.arman.dto.request.CreateContactChangeRequest;
import ru.arman.dto.request.VerifyContactChangeRequest;
import ru.arman.dto.response.ContactChangeRequestResponse;

import java.util.UUID;

public interface ContactChangeRequestService {
    ContactChangeRequestResponse createChangeRequest(
            UUID customerId,
            UUID contactId,
            CreateContactChangeRequest request
    );

    ContactChangeRequestResponse verifyChangeRequest(
            UUID customerId,
            UUID requestId,
            VerifyContactChangeRequest request
    );

    ContactChangeRequestResponse resendOtp(
            UUID customerId,
            UUID requestId
    );
}
