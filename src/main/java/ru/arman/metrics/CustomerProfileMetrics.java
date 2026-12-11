package ru.arman.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@RequiredArgsConstructor
public class CustomerProfileMetrics {

    private final MeterRegistry meterRegistry;

    @PostConstruct
    void registerBusinessCounters() {
        String[] counters = {
                "dbo.customer.profile.created",
                "dbo.customer.profile.read",
                "dbo.customer.profile.updated",
                "dbo.customer.contact.created",
                "dbo.customer.contact.read",
                "dbo.customer.contact.updated",
                "dbo.customer.contact.deleted",
                "dbo.customer.address.created",
                "dbo.customer.address.read",
                "dbo.customer.address.updated",
                "dbo.customer.address.deleted",
                "dbo.customer.contact.change.requested",
                "dbo.customer.contact.change.applied",
                "dbo.customer.profile.master_data.updated",
                "dbo.customer.contact.otp.generated",
                "dbo.customer.contact.otp.verified",
                "dbo.customer.contact.otp.invalid",
                "dbo.customer.contact.otp.expired",
                "dbo.customer.contact.otp.max_attempts",
                "dbo.customer.contact.otp.resent",
                "dbo.customer.contact.otp.resend.rejected",
                "dbo.customer.contact.change.rejected",
                "dbo.customer.contact.change.expired",
                "dbo.customer.master_data.events.processed",
                "dbo.customer.master_data.events.duplicate",
                "dbo.customer.master_data.events.processing.failed",
                "dbo.customer.dlt.events.registered",
                "dbo.customer.dlt.replay.requested",
                "dbo.customer.dlt.replay.published",
                "dbo.customer.dlt.replay.publish.failed"
        };

        for (String counter : counters) {
            Counter.builder(counter)
                    .description("Business operations in Customer Profile Service")
                    .register(meterRegistry);
        }
    }

    public void profileCreated() {
        incrementAfterCommit("dbo.customer.profile.created");
    }

    public void profileRead() {
        incrementAfterCommit("dbo.customer.profile.read");
    }

    public void profileUpdated() {
        incrementAfterCommit("dbo.customer.profile.updated");
    }

    public void contactCreated() {
        incrementAfterCommit("dbo.customer.contact.created");
    }

    public void contactsRead() {
        incrementAfterCommit("dbo.customer.contact.read");
    }

    public void contactUpdated() {
        incrementAfterCommit("dbo.customer.contact.updated");
    }

    public void contactDeleted() {
        incrementAfterCommit("dbo.customer.contact.deleted");
    }

    public void addressCreated() {
        incrementAfterCommit("dbo.customer.address.created");
    }

    public void addressesRead() {
        incrementAfterCommit("dbo.customer.address.read");
    }

    public void addressUpdated() {
        incrementAfterCommit("dbo.customer.address.updated");
    }

    public void addressDeleted() {
        incrementAfterCommit("dbo.customer.address.deleted");
    }

    public void contactChangeRequested() {
        incrementAfterCommit("dbo.customer.contact.change.requested");
    }

    public void contactChangeApplied() {
        incrementAfterCommit("dbo.customer.contact.change.applied");
    }

    public void masterDataUpdateApplied() {
        incrementAfterCommit("dbo.customer.profile.master_data.updated");
    }


    public void otpGenerated() { incrementNow("dbo.customer.contact.otp.generated"); }
    public void otpVerified() { incrementNow("dbo.customer.contact.otp.verified"); }
    public void otpInvalid() { incrementNow("dbo.customer.contact.otp.invalid"); }
    public void otpExpired() { incrementNow("dbo.customer.contact.otp.expired"); }
    public void otpMaxAttempts() { incrementNow("dbo.customer.contact.otp.max_attempts"); }
    public void otpResent() { incrementNow("dbo.customer.contact.otp.resent"); }
    public void otpResendRejected() { incrementNow("dbo.customer.contact.otp.resend.rejected"); }

    public void masterDataEventProcessed() { incrementNow("dbo.customer.master_data.events.processed"); }
    public void masterDataEventDuplicate() { incrementNow("dbo.customer.master_data.events.duplicate"); }
    public void masterDataEventProcessingFailed() { incrementNow("dbo.customer.master_data.events.processing.failed"); }

    public void dltEventRegistered() { incrementAfterCommit("dbo.customer.dlt.events.registered"); }
    public void dltReplayRequested() { incrementAfterCommit("dbo.customer.dlt.replay.requested"); }
    public void dltReplayPublished() { incrementAfterCommit("dbo.customer.dlt.replay.published"); }
    public void dltReplayPublishFailed() { incrementAfterCommit("dbo.customer.dlt.replay.publish.failed"); }

    public void contactChangeRejected() {
        incrementAfterCommit("dbo.customer.contact.change.rejected");
    }

    public void contactChangeExpired(int count) {
        if (count > 0) {
            incrementAfterCommit("dbo.customer.contact.change.expired", count);
        }
    }

    private void incrementNow(String name) {
        Counter.builder(name)
                .description("OTP outcomes in Customer Profile Service")
                .register(meterRegistry)
                .increment();
    }

    private void incrementAfterCommit(String name) {
        incrementAfterCommit(name, 1.0);
    }

    private void incrementAfterCommit(String name, double amount) {
        Runnable increment = () -> Counter.builder(name)
                .description("Committed business operations in Customer Profile Service")
                .register(meterRegistry)
                .increment(amount);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            increment.run();
                        }
                    }
            );
        } else {
            increment.run();
        }
    }
}
