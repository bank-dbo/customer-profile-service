package ru.arman.mapper;

import org.springframework.stereotype.Component;
import ru.arman.dto.response.ProfileAuditResponse;
import ru.arman.entity.ProfileAudit;

@Component
public class ProfileAuditMapper {
    public ProfileAuditResponse toResponse(ProfileAudit audit) {
        return new ProfileAuditResponse(
                audit.getId(),
                audit.getEntityType(),
                audit.getEntityId(),
                audit.getOperation(),
                audit.getChangedBy(),
                audit.getSource(),
                audit.getCorrelationId(),
                audit.getChanges(),
                audit.getCreatedAt()
        );
    }
}
