package ru.arman.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.entity.OutboxEvent;
import ru.arman.entity.OutboxStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    List<OutboxEvent> findAllByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            OutboxStatus status,
            Instant now
    );

    List<OutboxEvent> findAllByAggregateIdOrderByCreatedAtDesc(
            UUID aggregateId
    );

    @Query(value = """
        SELECT *
        FROM outbox_events
        WHERE status = 'NEW'
          AND next_attempt_at <= CURRENT_TIMESTAMP
        ORDER BY created_at ASC
        LIMIT :batchSize
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<OutboxEvent> findBatchForPublishing(
            @Param("batchSize") int batchSize
    );

    @Modifying
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = :status,
            e.publishedAt = :publishedAt,
            e.lockedAt = null,
            e.lockOwner = null
        WHERE e.id = :id
          AND e.status = 'PROCESSING'
          AND e.lockOwner = :workerId
        """)
    int markAsSent(
            @Param("id") UUID id,
            @Param("workerId") String workerId,
            @Param("status") OutboxStatus status,
            @Param("publishedAt") Instant publishedAt
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = :status,
            e.attempts = e.attempts + 1,
            e.nextAttemptAt = :nextAttemptAt,
            e.lastError = :lastError,
            e.lockedAt = null,
            e.lockOwner = null
        WHERE e.id = :id
          AND e.status = 'PROCESSING'
          AND e.lockOwner = :workerId
        """)
    int scheduleRetry(
            @Param("id") UUID id,
            @Param("workerId") String workerId,
            @Param("status") OutboxStatus status,
            @Param("nextAttemptAt") Instant nextAttemptAt,
            @Param("lastError") String lastError
    );

    @Modifying
    @Query(value = """
        UPDATE outbox_events
        SET status = 'NEW',
            locked_at = NULL,
            lock_owner = NULL,
            next_attempt_at = CURRENT_TIMESTAMP,
            last_error = 'Recovered after worker interruption'
        WHERE status = 'PROCESSING'
          AND locked_at < :threshold
    """, nativeQuery = true)
    int recoverStaleProcessing(
            @Param("threshold") Instant threshold
    );

    @Transactional
    @Modifying
    @Query("""
        UPDATE OutboxEvent e
        SET e.nextAttemptAt = :nextAttemptAt
        WHERE e.id = :id
        """)
    int updateNextAttemptAt(
            @Param("id") UUID id,
            @Param("nextAttemptAt") Instant nextAttemptAt
    );
}