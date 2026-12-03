package ru.arman.outbox;

import ru.arman.entity.OutboxEvent;

public interface OutboxPublisher {
    boolean  publish(OutboxEvent event);
}
