package ru.arman.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.arman.entity.ProfileAudit;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ProfileAuditRepository extends JpaRepository<ProfileAudit, UUID> {

    @Query("""
            SELECT audit
            FROM ProfileAudit audit
            WHERE audit.profile.customerId = :customerId
              AND (
                  audit.createdAt < :cursorCreatedAt
                  OR (
                      audit.createdAt = :cursorCreatedAt
                      AND audit.id < :cursorId
                  )
              )
            ORDER BY audit.createdAt DESC, audit.id DESC
            """)
    List<ProfileAudit> findNextPage(
            @Param("customerId") UUID customerId,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorId") UUID cursorId,
            Pageable pageable
    );

    @Query("""
        SELECT audit
        FROM ProfileAudit audit
        WHERE audit.profile.customerId = :customerId
        ORDER BY audit.createdAt DESC, audit.id DESC
        """)
    List<ProfileAudit> findFirstPage(
            @Param("customerId") UUID customerId,
            Pageable pageable
    );
}
