package ru.arman.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateContactChangeRequest(
        @NotBlank(message = "Новое значение контакта обязательно")
        @Size(max = 255, message = "Значение контакта не должно превышать 255 символов")
        String newContactValue
) {
}