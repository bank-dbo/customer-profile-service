package ru.arman.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.entity.ContactChangeStatus;
import ru.arman.metrics.CustomerProfileMetrics;
import ru.arman.repository.ContactChangeRequestRepository;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class ContactChangeRequestScheduler {

    private final ContactChangeRequestRepository contactChangeRequestRepository;
    private final CustomerProfileMetrics metrics;

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void expirePendingRequests() {
        Instant now = Instant.now();

        int expiredCount = contactChangeRequestRepository.expirePendingRequests(
                ContactChangeStatus.PENDING,
                ContactChangeStatus.EXPIRED,
                now
        );

        if (expiredCount > 0) {
            metrics.contactChangeExpired(expiredCount);
            log.info("Expired contact change requests: count={}", expiredCount);
        }
    }
}