package ru.arman.dto.response;

import java.util.List;

public record ProfileAuditPageResponse(
        List<ProfileAuditResponse> items,
        String nextCursor,
        boolean hasNext
) {
}
