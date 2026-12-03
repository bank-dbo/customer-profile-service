package ru.arman.messaging.service;

import java.util.UUID;

public interface DltReplayTransactionService {
    void claimForReplay(UUID eventId);

    void markAsReplayed(UUID replayId);

    void markAsFailed(UUID replayId);
}
