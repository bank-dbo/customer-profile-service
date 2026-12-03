package ru.arman.security;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CurrentCustomer {
    public UUID getCustomerId(Jwt jwt) {
        String customerId = jwt.getClaimAsString("customerId");

        if (customerId == null || customerId.isBlank()) {
            throw new IllegalStateException(
                    "В JWT отсутствует customerId"
            );
        }

        return UUID.fromString(customerId);
    }
}