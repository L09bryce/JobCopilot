package com.careerpilot.jobs.application;

import com.careerpilot.jobs.domain.JobListing;
import com.careerpilot.jobs.domain.JobOpportunity;
import com.careerpilot.jobs.domain.JobSourceProvider;
import com.careerpilot.jobs.domain.StoredJobRecommendation;
import com.careerpilot.jobs.infrastructure.JobOpportunityRepository;
import com.careerpilot.jobs.infrastructure.StoredJobRecommendationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class JobDiscoveryPersistence {
    private final JobOpportunityRepository opportunityRepository;
    private final StoredJobRecommendationRepository recommendationRepository;

    public JobDiscoveryPersistence(JobOpportunityRepository opportunityRepository,
                                  StoredJobRecommendationRepository recommendationRepository) {
        this.opportunityRepository = opportunityRepository;
        this.recommendationRepository = recommendationRepository;
    }

    @Transactional
    public void save(UUID userId, AnalyzedJobListing analyzed, String canonicalUrl,
                     int matchPercentage, int matchedRequirements, boolean recommended) {
        String externalId = sha256(canonicalUrl);
        JobListing listing = new JobListing(JobSourceProvider.USER_SUBMITTED_PAGE, externalId,
                analyzed.title(), analyzed.employer(), analyzed.location(), null, null, null,
                null, null, null, canonicalUrl, analyzed.description());
        JobOpportunity opportunity = opportunityRepository.findByCanonicalUrl(canonicalUrl)
                .orElseGet(() -> new JobOpportunity(listing));
        if (opportunity.getId() != null) {
            opportunity.update(listing);
        }
        opportunity = opportunityRepository.save(opportunity);

        JobOpportunity savedOpportunity = opportunity;
        StoredJobRecommendation recommendation = recommendationRepository
                .findByUserIdAndOpportunityId(userId, savedOpportunity.getId())
                .orElseGet(() -> new StoredJobRecommendation(userId, savedOpportunity, analyzed,
                        matchPercentage, matchedRequirements, recommended));
        recommendation.update(analyzed, matchPercentage, matchedRequirements, recommended);
        recommendationRepository.save(recommendation);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
