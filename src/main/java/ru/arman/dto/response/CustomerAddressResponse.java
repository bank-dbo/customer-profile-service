package ru.arman.dto.response;

import ru.arman.entity.AddressType;

import java.time.Instant;
import java.util.UUID;

public record CustomerAddressResponse(
        UUID id,
        AddressType addressType,
        String country,
        String region,
        String city,
        String street,
        String house,
        String building,
        String apartment,
        String postalCode,
        boolean isPrimary,
        Instant createdAt,
        Instant updatedAt
) {
}
