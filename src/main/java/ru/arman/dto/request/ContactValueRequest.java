package ru.arman.dto.request;

import ru.arman.entity.ContactType;

public interface ContactValueRequest {
    ContactType contactType();

    String contactValue();
}
