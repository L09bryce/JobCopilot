package com.careerpilot.jobs.infrastructure;

import com.careerpilot.jobs.domain.StoredJobRecommendation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StoredJobRecommendationRepository
        extends JpaRepository<StoredJobRecommendation, UUID> {
    Optional<StoredJobRecommendation> findByUserIdAndOpportunityId(UUID userId, UUID opportunityId);

    @EntityGraph(attributePaths = "opportunity")
    List<StoredJobRecommendation> findAllByUserIdAndRecommendedTrueOrderByMatchPercentageDescAssessedAtDesc(
            UUID userId);
}
