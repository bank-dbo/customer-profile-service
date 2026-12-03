package ru.arman.messaging.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.arman.entity.DltEvent;
import ru.arman.entity.DltEventStatus;
import ru.arman.messaging.dto.DltEventPageResponse;
import ru.arman.messaging.service.DltReplayTransactionService;
import ru.arman.pagination.CursorCodec;
import ru.arman.pagination.CursorPosition;
import ru.arman.messaging.service.DltEventService;

import java.util.UUID;

@RestController
@RequestMapping("/api/dlt-events")
@RequiredArgsConstructor
public class DltEventController {
    private final DltEventService dltEventService;
    private final CursorCodec cursorCodec;
    private final DltReplayTransactionService dltReplayTransactionService;

    @GetMapping
    public DltEventPageResponse findEvents(
            @RequestParam(defaultValue = "NEW") DltEventStatus status,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int limit
    ) {
        CursorPosition position = cursor == null
                ? null
                : cursorCodec.decode(cursor);

        return dltEventService.findEvents(
                status,
                position,
                limit
        );
    }

    @GetMapping("/{eventId}")
    public DltEvent findById(@PathVariable UUID eventId) {
        return dltEventService.findById(eventId);
    }

    @PostMapping("/{eventId}/replay")
    public ResponseEntity<Void> replay(@PathVariable UUID eventId) {
        dltReplayTransactionService.claimForReplay(eventId);
        return ResponseEntity.noContent().build();
    }
}