package com.careerpilot.jobs.infrastructure;

import com.careerpilot.jobs.domain.JobOpportunity;
import com.careerpilot.jobs.domain.JobSourceProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface JobOpportunityRepository extends JpaRepository<JobOpportunity, UUID> {
    Optional<JobOpportunity> findBySourceProviderAndExternalId(
            JobSourceProvider sourceProvider, String externalId);

    Optional<JobOpportunity> findByCanonicalUrl(String canonicalUrl);
}
