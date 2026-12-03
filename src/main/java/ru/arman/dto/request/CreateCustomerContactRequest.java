package ru.arman.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.arman.entity.ContactType;
import ru.arman.validation.annotation.ValidContactValue;

@ValidContactValue
public record CreateCustomerContactRequest(

        @NotNull(message = "Тип контакта обязателен")
        ContactType contactType,

        @NotBlank(message = "Значение контакта обязательно")
        @Size(max = 255, message = "Значение контакта не должно превышать 255 символов")
        String contactValue,

        Boolean isPrimary

) implements ContactValueRequest {
}