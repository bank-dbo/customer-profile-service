package ru.arman.exception;

public class CustomerContactNotFoundException extends RuntimeException {
    public CustomerContactNotFoundException(String message) {
        super(message);
    }
}
