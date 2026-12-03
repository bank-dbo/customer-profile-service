package ru.arman.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.arman.entity.ContactChangeRequest;
import ru.arman.entity.ContactChangeStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContactChangeRequestRepository  extends JpaRepository<ContactChangeRequest, UUID> {

    List<ContactChangeRequest> findAllByContact_Id(UUID contactId);

    Optional<ContactChangeRequest> findByIdAndContact_Profile_CustomerId(
            UUID id,
            UUID customerId
    );

    boolean existsByContact_IdAndStatusIn(
            UUID contactId,
            List<ContactChangeStatus> statuses
    );

    @Modifying
    @Query("""
        UPDATE ContactChangeRequest r
        SET r.status = :expired,
            r.updatedAt = :now
        WHERE r.status = :pending
          AND r.expiresAt <= :now
        """)
    int expirePendingRequests(
            @Param("pending") ContactChangeStatus pending,
            @Param("expired") ContactChangeStatus expired,
            @Param("now") Instant now
    );
}