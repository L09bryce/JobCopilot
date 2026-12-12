package com.careerpilot.jobs.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static jakarta.persistence.GenerationType.UUID;

@Entity
@Table(name = "job_opportunities", uniqueConstraints = {
        @UniqueConstraint(name = "uk_job_provider_external_id",
                columnNames = {"source_provider", "external_id"}),
        @UniqueConstraint(name = "uk_job_canonical_url", columnNames = "canonical_url")
})
public class JobOpportunity {
    @Id
    @GeneratedValue(strategy = UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_provider", nullable = false, length = 32)
    private JobSourceProvider sourceProvider;

    @Column(name = "external_id", nullable = false, length = 200)
    private String externalId;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(length = 300)
    private String employer;

    @Column(length = 500)
    private String location;

    @Column(name = "workplace_type", length = 32)
    private String workplaceType;

    @Column(name = "employment_type", length = 100)
    private String employmentType;

    @Column(name = "experience_level", length = 100)
    private String experienceLevel;

    @Column(precision = 12, scale = 2)
    private BigDecimal minimumSalary;

    @Column(precision = 12, scale = 2)
    private BigDecimal maximumSalary;

    @Column(length = 3)
    private String salaryCurrency;

    @Column(nullable = false, length = 2048)
    private String canonicalUrl;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, updatable = false)
    private Instant firstSeenAt;

    @Column(nullable = false)
    private Instant lastSeenAt;

    @Version
    private Long version;

    protected JobOpportunity() {
    }

    public JobOpportunity(JobListing listing) {
        update(listing);
        firstSeenAt = Instant.now();
    }

    public void update(JobListing listing) {
        sourceProvider = listing.provider();
        externalId = listing.externalId();
        refresh(listing);
    }

    public void refresh(JobListing listing) {
        title = listing.title();
        employer = listing.employer();
        location = listing.location();
        workplaceType = listing.workplaceType();
        employmentType = listing.employmentType();
        experienceLevel = listing.experienceLevel();
        minimumSalary = listing.minimumSalary();
        maximumSalary = listing.maximumSalary();
        salaryCurrency = listing.salaryCurrency();
        canonicalUrl = listing.canonicalUrl();
        description = listing.description();
        lastSeenAt = Instant.now();
    }

    @PrePersist
    void setTimestamps() {
        Instant now = Instant.now();
        if (firstSeenAt == null) {
            firstSeenAt = now;
        }
        if (lastSeenAt == null) {
            lastSeenAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public JobSourceProvider getSourceProvider() {
        return sourceProvider;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getTitle() {
        return title;
    }

    public String getEmployer() {
        return employer;
    }

    public String getLocation() {
        return location;
    }

    public String getWorkplaceType() {
        return workplaceType;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public String getExperienceLevel() {
        return experienceLevel;
    }

    public BigDecimal getMinimumSalary() {
        return minimumSalary;
    }

    public BigDecimal getMaximumSalary() {
        return maximumSalary;
    }

    public String getSalaryCurrency() {
        return salaryCurrency;
    }

    public String getCanonicalUrl() {
        return canonicalUrl;
    }

    public String getDescription() {
        return description;
    }

    public Instant getFirstSeenAt() {
        return firstSeenAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }
}
