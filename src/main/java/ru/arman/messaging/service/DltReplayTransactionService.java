package ru.arman.messaging.service;

import ru.arman.messaging.dto.DltReplayClaim;

import java.util.UUID;

public interface DltReplayTransactionService {
    DltReplayClaim claimForReplay(UUID eventId);

    void markAsReplayed(UUID replayId);

    void markAsFailed(UUID replayId);
}
