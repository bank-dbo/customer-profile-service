package ru.arman.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.arman.entity.ProcessedEvent;
import ru.arman.entity.ProcessedEventId;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, ProcessedEventId> {
    @Modifying
    @Query(value = """
        INSERT INTO processed_events (
            event_id,
            consumer_name,
            event_type,
            processed_at
        )
        VALUES (
            :eventId,
            :consumerName,
            :eventType,
            CURRENT_TIMESTAMP
        )
        ON CONFLICT (event_id, consumer_name) DO NOTHING
        """, nativeQuery = true)
    int registerIfNotProcessed(
            @Param("eventId") UUID eventId,
            @Param("consumerName") String consumerName,
            @Param("eventType") String eventType
    );
}
