package ru.arman.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@RequiredArgsConstructor
public class CustomerProfileMetrics {

    private final MeterRegistry meterRegistry;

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

    private void incrementAfterCommit(String name) {
        Runnable increment = () -> Counter.builder(name)
                .description("Committed business operations in Customer Profile Service")
                .register(meterRegistry)
                .increment();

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
