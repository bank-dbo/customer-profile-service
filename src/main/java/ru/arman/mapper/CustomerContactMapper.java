package ru.arman.mapper;

import org.springframework.stereotype.Component;
import ru.arman.dto.request.CreateCustomerContactRequest;
import ru.arman.dto.response.CustomerContactResponse;
import ru.arman.entity.CustomerContact;
import ru.arman.entity.CustomerProfile;

@Component
public class CustomerContactMapper {

    public CustomerContact toEntity(
            CustomerProfile profile,
            CreateCustomerContactRequest request
    ) {
        CustomerContact contact = new CustomerContact();

        contact.setProfile(profile);
        contact.setContactType(request.contactType());
        contact.setContactValue(request.contactValue());
        contact.setIsPrimary(
                Boolean.TRUE.equals(request.isPrimary())
        );
        contact.setIsVerified(false);
        contact.setVerifiedAt(null);

        return contact;
    }

    public CustomerContactResponse toResponse(CustomerContact contact) {
        return new CustomerContactResponse(
                contact.getId(),
                contact.getContactType(),
                contact.getContactValue(),
                contact.getIsPrimary(),
                contact.getIsVerified(),
                contact.getVerifiedAt(),
                contact.getCreatedAt(),
                contact.getUpdatedAt()
        );
    }
}