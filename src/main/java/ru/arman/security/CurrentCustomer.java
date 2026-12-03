package ru.arman.security;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;

@Component
public class CurrentCustomer {
    public UUID getCustomerId(Jwt jwt) {
        String customerId = Objects.requireNonNull(
                jwt.getClaimAsString("customerId"),
                "JWT must contain a validated customerId claim"
        );

        return UUID.fromString(customerId);
    }
}