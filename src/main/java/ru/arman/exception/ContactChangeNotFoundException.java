package ru.arman.exception;

public class ContactChangeNotFoundException extends RuntimeException {
    public ContactChangeNotFoundException(String message) {
        super(message);
    }
}
