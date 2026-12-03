package ru.arman.mapper;

import org.springframework.stereotype.Component;
import ru.arman.dto.response.ContactChangeRequestResponse;
import ru.arman.entity.ContactChangeRequest;

@Component
public class ContactChangeRequestMapper {

    public ContactChangeRequestResponse toResponse(
            ContactChangeRequest request
    ) {
        return new ContactChangeRequestResponse(
                request.getId(),
                request.getContact().getId(),
                request.getContactType(),
                request.getNewContactValue(),
                request.getStatus(),
                request.getExpiresAt(),
                request.getVerifiedAt(),
                request.getAppliedAt(),
                request.getCreatedAt()
        );
    }
}