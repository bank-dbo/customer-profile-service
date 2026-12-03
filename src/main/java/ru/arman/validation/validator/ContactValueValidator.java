package ru.arman.validation.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ru.arman.dto.request.ContactValueRequest;
import ru.arman.validation.annotation.ValidContactValue;


public class ContactValueValidator
        implements ConstraintValidator<ValidContactValue, ContactValueRequest> {

    @Override
    public boolean isValid(
            ContactValueRequest request,
            ConstraintValidatorContext context
    ) {
        if (request == null
                || request.contactType() == null
                || request.contactValue() == null
                || request.contactValue().isBlank()) {
            return true;
        }

        return ContactValueRules.isValid(
                request.contactType(),
                request.contactValue()
        );
    }
}
