package ru.arman.entity;

public enum OutboxStatus {
    NEW,
    PROCESSING,
    SENT,
    FAILED
}
