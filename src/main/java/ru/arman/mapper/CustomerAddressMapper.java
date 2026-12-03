package ru.arman.mapper;

import org.springframework.stereotype.Component;
import ru.arman.dto.request.CreateCustomerAddressRequest;
import ru.arman.dto.response.CustomerAddressResponse;
import ru.arman.entity.CustomerAddress;
import ru.arman.entity.CustomerProfile;

@Component
public class CustomerAddressMapper {
    public CustomerAddress toEntity(
            CustomerProfile profile,
            CreateCustomerAddressRequest request
    ) {
        CustomerAddress address = new CustomerAddress();

        address.setProfile(profile);
        address.setAddressType(request.addressType());
        address.setCountry(request.country());
        address.setRegion(request.region());
        address.setCity(request.city());
        address.setStreet(request.street());
        address.setHouse(request.house());
        address.setBuilding(request.building());
        address.setApartment(request.apartment());
        address.setPostalCode(request.postalCode());
        address.setPrimary(Boolean.TRUE.equals(request.isPrimary()));

        return address;
    }

    public CustomerAddressResponse toResponse(CustomerAddress address) {
        return new CustomerAddressResponse(
                address.getId(),
                address.getAddressType(),
                address.getCountry(),
                address.getRegion(),
                address.getCity(),
                address.getStreet(),
                address.getHouse(),
                address.getBuilding(),
                address.getApartment(),
                address.getPostalCode(),
                address.isPrimary(),
                address.getCreatedAt(),
                address.getUpdatedAt()
        );
    }
}
