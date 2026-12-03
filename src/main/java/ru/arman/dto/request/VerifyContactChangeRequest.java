package ru.arman.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyContactChangeRequest(
        @NotBlank(message = "Код подтверждения обязателен")
        @Pattern(
                regexp = "^\\d{6}$",
                message = "Код подтверждения должен состоять из 6 цифр"
        )
        String code
) {
}