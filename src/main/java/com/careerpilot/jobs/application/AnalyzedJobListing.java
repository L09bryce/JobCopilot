package com.careerpilot.jobs.application;

import java.util.List;

public record AnalyzedJobListing(
        String title,
        String employer,
        String location,
        String url,
        String description,
        boolean roleRelevant,
        String roleRationale,
        List<RequirementAssessment> requirements
) {
    public AnalyzedJobListing {
        requirements = List.copyOf(requirements);
    }
}
