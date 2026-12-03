package ru.arman.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.arman.entity.AddressType;

public record CreateCustomerAddressRequest(
        @NotNull
        AddressType addressType,

        @NotBlank
        @Size(max = 100)
        String country,

        @Size(max = 150)
        String region,

        @NotBlank
        @Size(max = 150)
        String city,

        @Size(max = 255)
        String street,

        @Size(max = 50)
        String house,

        @Size(max = 50)
        String building,

        @Size(max = 50)
        String apartment,

        @Size(max = 20)
        String postalCode,

        Boolean isPrimary
) {
}
