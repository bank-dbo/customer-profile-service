package ru.arman.outbox;

public interface OutboxWorker {
    void processBatch();
}
