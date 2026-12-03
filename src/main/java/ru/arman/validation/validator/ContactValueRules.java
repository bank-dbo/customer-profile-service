package ru.arman.validation.validator;

import org.apache.commons.validator.routines.EmailValidator;
import ru.arman.entity.ContactType;

import java.util.regex.Pattern;

public final class ContactValueRules {

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+[1-9]\\d{7,14}$");

    private static final EmailValidator EMAIL_VALIDATOR =
            EmailValidator.getInstance();

    private ContactValueRules() {
    }

    public static boolean isValid(ContactType contactType, String value) {
        if (contactType == null || value == null || value.isBlank()) {
            return false;
        }

        return switch (contactType) {
            case PHONE -> PHONE_PATTERN.matcher(value).matches();
            case EMAIL -> EMAIL_VALIDATOR.isValid(value);
        };
    }
}