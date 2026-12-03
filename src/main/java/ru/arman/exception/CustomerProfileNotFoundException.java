package ru.arman.exception;

import java.util.UUID;

public class CustomerProfileNotFoundException extends RuntimeException {
    public CustomerProfileNotFoundException(UUID customerId) {
        super("Профиль клиента не найден: " + customerId);
    }
}