package ru.arman.security;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CustomerIdClaimValidator
        implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error INVALID_CUSTOMER_ID =
            new OAuth2Error(
                    "invalid_token",
                    "JWT contains an invalid customerId claim",
                    null
            );

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Object claim = jwt.getClaims().get("customerId");

        if (!(claim instanceof String customerId)
                || customerId.isBlank()) {
            return OAuth2TokenValidatorResult.failure(
                    INVALID_CUSTOMER_ID
            );
        }

        try {
            UUID parsed = UUID.fromString(customerId);

            if (!parsed.toString().equalsIgnoreCase(customerId)) {
                return OAuth2TokenValidatorResult.failure(
                        INVALID_CUSTOMER_ID
                );
            }

            return OAuth2TokenValidatorResult.success();

        } catch (IllegalArgumentException exception) {
            return OAuth2TokenValidatorResult.failure(
                    INVALID_CUSTOMER_ID
            );
        }
    }
}