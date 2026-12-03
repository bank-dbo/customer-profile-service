package ru.arman.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.arman.dto.response.ProfileAuditPageResponse;
import ru.arman.pagination.CursorCodec;
import ru.arman.pagination.CursorPosition;
import ru.arman.security.CurrentCustomer;
import ru.arman.service.ProfileAuditService;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles")
@RequiredArgsConstructor
public class ProfileAuditController {
    private final ProfileAuditService profileAuditService;
    private final CursorCodec cursorCodec;
    private final CurrentCustomer currentCustomer;

    @PreAuthorize("hasAuthority('SCOPE_profile.read')")
    @GetMapping("/me/audit")
    public ResponseEntity<ProfileAuditPageResponse> getAuditHistory(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String cursor
    ) {
        UUID customerId = currentCustomer.getCustomerId(jwt);
        CursorPosition position = cursor == null || cursor.isBlank()
                ? null
                : cursorCodec.decode(cursor);

        return ResponseEntity.ok(
                profileAuditService.getAuditHistory(customerId, position)
        );
    }
}