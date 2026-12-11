package ru.arman.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "customer_profiles")
public class CustomerProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "middle_name", length = 100)
    private String middleName;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "master_data_version", nullable = false)
    private Long masterDataVersion = 0L;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant  createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant  updatedAt;

    @OneToMany(mappedBy = "profile",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<CustomerContact> contacts = new ArrayList<>();

    @OneToMany(
            mappedBy = "profile",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<CustomerAddress> addresses = new ArrayList<>();

    @OneToOne(
            mappedBy = "profile",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private CustomerSettings settings;

    @OneToMany(mappedBy = "profile")
    private Set<ProfileAudit> profileAudits = new LinkedHashSet<>();

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void addContact(CustomerContact contact) {
        contacts.add(contact);
        contact.setProfile(this);
    }

    public void removeContact(CustomerContact contact) {
        contacts.remove(contact);
        contact.setProfile(null);
    }

    public void addAddress(CustomerAddress address) {
        addresses.add(address);
        address.setProfile(this);
    }

    public void removeAddress(CustomerAddress address) {
        addresses.remove(address);
        address.setProfile(null);
    }

    public void setSettings(CustomerSettings settings) {
        this.settings = settings;

        if (settings != null) {
            settings.setProfile(this);
        }
    }
}