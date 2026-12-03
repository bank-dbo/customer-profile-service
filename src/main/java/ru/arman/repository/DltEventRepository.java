package ru.arman.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.arman.entity.DltEvent;
import ru.arman.entity.DltEventStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DltEventRepository extends JpaRepository<DltEvent, UUID> {
    @Modifying
    @Query(value = """
            INSERT INTO dlt_events (
                event_id,
                event_type,
                payload,
                exception_message,
                correlation_id,
                status,
                created_at
            )
            VALUES (
                :eventId,
                :eventType,
                CAST(:payload AS jsonb),
                :exceptionMessage,
                :correlationId,
                'NEW',
                CURRENT_TIMESTAMP
            )
            ON CONFLICT (event_id) DO UPDATE
            SET event_type = EXCLUDED.event_type,
                payload = EXCLUDED.payload,
                exception_message = EXCLUDED.exception_message,
                correlation_id = EXCLUDED.correlation_id,
                status = 'NEW',
                replayed_at = NULL,
                replay_id = NULL,
                replay_started_at = NULL
            """, nativeQuery = true)
    int registerOrUpdate(
            @Param("eventId") UUID eventId,
            @Param("eventType") String eventType,
            @Param("payload") String payload,
            @Param("exceptionMessage") String exceptionMessage,
            @Param("correlationId") String correlationId
    );

    @Query(value = """
        SELECT *
        FROM dlt_events
        WHERE status = :status
        ORDER BY created_at ASC, event_id ASC
        LIMIT :limit
        """, nativeQuery = true)
    List<DltEvent> findFirstBatch(
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Query(value = """
        SELECT *
        FROM dlt_events
        WHERE status = :status
          AND (created_at, event_id) >
              (:cursorCreatedAt, :cursorEventId)
        ORDER BY created_at ASC, event_id ASC
        LIMIT :limit
        """, nativeQuery = true)
    List<DltEvent> findNextBatch(
            @Param("status") String status,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorEventId") UUID cursorEventId,
            @Param("limit") int limit
    );

    @Modifying
    @Query(value = """
        UPDATE dlt_events
        SET status = 'REPLAYING',
            replay_id = :replayId,
            replay_started_at = CURRENT_TIMESTAMP
        WHERE event_id = :eventId
          AND status IN ('NEW', 'FAILED')
    """, nativeQuery = true)
    int claimForReplay(
            @Param("eventId") UUID eventId,
            @Param("replayId") UUID replayId
    );

    @Modifying
    @Query(value = """
        UPDATE dlt_events
            SET status = 'REPLAYED',
            replayed_at = CURRENT_TIMESTAMP,
            replay_started_at = NULL
        WHERE event_id = :eventId
          AND status = 'REPLAYING'
        """, nativeQuery = true)
    int markAsReplayed(@Param("eventId") UUID eventId);

    @Modifying
    @Query(value = """
        UPDATE dlt_events
        SET status = 'NEW',
            replay_started_at = NULL
        WHERE event_id = :eventId
          AND status = 'REPLAYING'
        """, nativeQuery = true)
    int releaseReplay(@Param("eventId") UUID eventId);

    Optional<DltEvent> findByReplayId(UUID replayId);

    @Modifying
    @Query("""
    UPDATE DltEvent e
    SET e.status = :newStatus,
        e.replayedAt = :replayedAt,
        e.replayStartedAt = null
    WHERE e.replayId = :replayId
      AND e.status = :currentStatus
    """)
    int markAsReplayed(
            @Param("replayId") UUID replayId,
            @Param("replayedAt") Instant replayedAt,
            @Param("currentStatus") DltEventStatus currentStatus,
            @Param("newStatus") DltEventStatus newStatus
    );

    @Modifying
    @Query("""
    UPDATE DltEvent e
    SET e.status = :newStatus,
        e.replayStartedAt = null
    WHERE e.replayId = :replayId
      AND e.status = :currentStatus
    """)
    int markAsFailed(
            @Param("replayId") UUID replayId,
            @Param("currentStatus") DltEventStatus currentStatus,
            @Param("newStatus") DltEventStatus newStatus
    );
}
