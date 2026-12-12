package com.careerpilot.jobs.application;

import java.util.List;
import java.util.UUID;

public record JobRecommendationResult(
        UUID id,
        UUID opportunityId,
        String title,
        String employer,
        String location,
        String url,
        boolean roleRelevant,
        String roleRationale,
        int matchPercentage,
        int matchedRequirements,
        int totalRequirements,
        boolean recommended,
        List<RequirementAssessment> requirements
) {
    public JobRecommendationResult {
        requirements = List.copyOf(requirements);
    }
}
