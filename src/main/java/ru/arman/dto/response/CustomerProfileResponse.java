package ru.arman.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record CustomerProfileResponse(
        UUID customerId,
        String firstName,
        String lastName,
        String middleName,
        LocalDate birthDate) {
}