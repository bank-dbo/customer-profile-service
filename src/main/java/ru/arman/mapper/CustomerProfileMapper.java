package ru.arman.mapper;

import org.springframework.stereotype.Component;
import ru.arman.dto.request.CreateCustomerProfileRequest;
import ru.arman.dto.response.CustomerProfileResponse;
import ru.arman.entity.CustomerProfile;

import java.util.UUID;

@Component
public class CustomerProfileMapper {
    public CustomerProfile toEntity(
            UUID customerId,
            CreateCustomerProfileRequest request
    ) {
        CustomerProfile profile = new CustomerProfile();

        profile.setCustomerId(customerId);
        profile.setFirstName(request.firstName());
        profile.setLastName(request.lastName());
        profile.setMiddleName(request.middleName());
        profile.setBirthDate(request.birthDate());

        return profile;
    }

    public CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getCustomerId(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getMiddleName(),
                profile.getBirthDate()
        );
    }

}
