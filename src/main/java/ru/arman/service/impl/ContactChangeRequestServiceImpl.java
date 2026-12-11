package ru.arman.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.dto.request.CreateContactChangeRequest;
import ru.arman.dto.request.VerifyContactChangeRequest;
import ru.arman.dto.response.ContactChangeRequestResponse;
import ru.arman.dto.response.GeneratedOtp;
import ru.arman.entity.ContactChangeRequest;
import ru.arman.entity.ContactChangeStatus;
import ru.arman.entity.CustomerContact;
import ru.arman.entity.OtpVerificationResult;
import ru.arman.exception.ContactChangeNotFoundException;
import ru.arman.exception.CustomerContactNotFoundException;
import ru.arman.mapper.ContactChangeRequestMapper;
import ru.arman.metrics.CustomerProfileMetrics;
import ru.arman.repository.ContactChangeRequestRepository;
import ru.arman.repository.CustomerContactRepository;
import ru.arman.repository.CustomerProfileRepository;
import ru.arman.exception.ProfileNotFoundException;
import ru.arman.service.ContactChangeRequestService;
import ru.arman.validation.validator.ContactValueRules;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class ContactChangeRequestServiceImpl
        implements ContactChangeRequestService {

    private final CustomerContactRepository customerContactRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final ContactChangeRequestRepository contactChangeRequestRepository;
    private final ContactChangeRequestMapper contactChangeRequestMapper;
    private final ContactOtpService contactOtpService;
    private final CustomerProfileMetrics metrics;

    @Override
    @Transactional
    public ContactChangeRequestResponse createChangeRequest(
            UUID customerId,
            UUID contactId,
            CreateContactChangeRequest request
    ) {
        ensureActiveProfile(customerId);
        CustomerContact contact = customerContactRepository
                .findByIdAndProfile_CustomerIdAndDeletedAtIsNull(contactId, customerId)
                .orElseThrow(() -> new CustomerContactNotFoundException(
                        "Контакт не найден: " + contactId
                ));

        if (contact.getContactValue().equals(request.newContactValue())) {
            throw new IllegalArgumentException(
                    "Новое значение контакта совпадает с текущим"
            );
        }

        if (!ContactValueRules.isValid(
                contact.getContactType(),
                request.newContactValue()
        )) {
            throw new IllegalArgumentException(
                    "Некорректное значение контакта"
            );
        }

        if (contactChangeRequestRepository.existsByContact_IdAndStatusIn(
                contactId,
                List.of(ContactChangeStatus.PENDING,
                        ContactChangeStatus.VERIFIED,
                        ContactChangeStatus.PROCESSING)
        )) {
            throw new IllegalArgumentException(
                    "Для этого контакта уже существует активная заявка на изменение"
            );
        }

        ContactChangeRequest changeRequest = new ContactChangeRequest();
        changeRequest.setContact(contact);
        changeRequest.setContactType(contact.getContactType());
        changeRequest.setNewContactValue(request.newContactValue());
        changeRequest.setStatus(ContactChangeStatus.PENDING);
        changeRequest.setExpiresAt(Instant.now().plus(Duration.ofMinutes(10)));

        UUID verificationReferenceId = UUID.randomUUID();
        changeRequest.setVerificationReferenceId(verificationReferenceId);

        GeneratedOtp generatedOtp = contactOtpService.generateOtp();

        ContactChangeRequest savedRequest = contactChangeRequestRepository.save(changeRequest);

        contactOtpService.saveOtp(
                verificationReferenceId,
                generatedOtp.codeHash()
        );
        metrics.contactChangeRequested();

        return contactChangeRequestMapper.toResponse(savedRequest);
    }

    @Override
    @Transactional
    public ContactChangeRequestResponse verifyChangeRequest(
            UUID customerId,
            UUID requestId,
            VerifyContactChangeRequest request
    ) {
        ensureActiveProfile(customerId);
        ContactChangeRequest changeRequest = contactChangeRequestRepository
                .findByIdAndContact_Profile_CustomerId(requestId, customerId)
                .orElseThrow(() -> new ContactChangeNotFoundException(
                        "Заявка на изменение контакта не найдена: " + requestId
                ));

        if (changeRequest.getStatus() != ContactChangeStatus.PENDING) {
            throw new IllegalArgumentException(
                    "Заявка не ожидает подтверждения"
            );
        }

        if (!changeRequest.getExpiresAt().isAfter(Instant.now())) {
            changeRequest.setStatus(ContactChangeStatus.EXPIRED);
            metrics.contactChangeExpired(1);
            return contactChangeRequestMapper.toResponse(changeRequest);
        }

        OtpVerificationResult verificationResult = contactOtpService.verifyOtp(
                changeRequest.getVerificationReferenceId(),
                request.code()
        );

        if (verificationResult == OtpVerificationResult.INVALID) {
            throw new IllegalArgumentException("Неверный код подтверждения");
        }

        if (verificationResult == OtpVerificationResult.EXPIRED) {
            throw new IllegalArgumentException("Код подтверждения истёк или больше недоступен");
        }

        if (verificationResult == OtpVerificationResult.MAX_ATTEMPTS) {
            changeRequest.setStatus(ContactChangeStatus.REJECTED);
            metrics.contactChangeRejected();
            return contactChangeRequestMapper.toResponse(changeRequest);
        }

        Instant now = Instant.now();

        changeRequest.setStatus(ContactChangeStatus.VERIFIED);
        changeRequest.setVerifiedAt(now);

        CustomerContact contact = changeRequest.getContact();
        contact.setContactValue(changeRequest.getNewContactValue());
        contact.setIsVerified(true);
        contact.setVerifiedAt(now);

        changeRequest.setStatus(ContactChangeStatus.APPLIED);
        changeRequest.setAppliedAt(now);
        metrics.contactChangeApplied();

        return contactChangeRequestMapper.toResponse(changeRequest);
    }

    @Override
    @Transactional
    public ContactChangeRequestResponse resendOtp(UUID customerId, UUID requestId) {
        ensureActiveProfile(customerId);
        ContactChangeRequest changeRequest = contactChangeRequestRepository
                .findByIdAndContact_Profile_CustomerId(requestId, customerId)
                .orElseThrow(() -> new ContactChangeNotFoundException(
                        "Заявка на изменение контакта не найдена: " + requestId
                ));

        if (changeRequest.getStatus() != ContactChangeStatus.PENDING) {
            throw new IllegalArgumentException("Заявка не ожидает подтверждения");
        }

        Instant now = Instant.now();

        if (!changeRequest.getExpiresAt().isAfter(now)) {
            changeRequest.setStatus(ContactChangeStatus.EXPIRED);
            return contactChangeRequestMapper.toResponse(changeRequest);
        }

        contactOtpService.resendOtp(
                changeRequest.getVerificationReferenceId(),
                changeRequest.getExpiresAt()
        );

        return contactChangeRequestMapper.toResponse(changeRequest);
    }
    private void ensureActiveProfile(UUID customerId) {
        customerProfileRepository.findByCustomerIdAndIsActiveTrue(customerId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Активный профиль клиента не найден: " + customerId
                ));
    }

}
