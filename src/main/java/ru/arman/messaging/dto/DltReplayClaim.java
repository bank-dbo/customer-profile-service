package ru.arman.messaging.dto;

import ru.arman.entity.DltEvent;

import java.util.UUID;

public record DltReplayClaim(DltEvent dltEvent,
                             UUID replayId) {
}
