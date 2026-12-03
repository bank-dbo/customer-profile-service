package ru.arman.service;

import ru.arman.dto.response.ProfileAuditPageResponse;
import ru.arman.pagination.CursorPosition;

import java.util.UUID;

public interface ProfileAuditService {
    public ProfileAuditPageResponse getAuditHistory(
            UUID customerId,
            CursorPosition cursor
    );
}
