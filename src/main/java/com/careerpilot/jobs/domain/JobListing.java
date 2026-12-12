package com.careerpilot.jobs.domain;

import java.math.BigDecimal;

public record JobListing(
        JobSourceProvider provider,
        String externalId,
        String title,
        String employer,
        String location,
        String workplaceType,
        String employmentType,
        String experienceLevel,
        BigDecimal minimumSalary,
        BigDecimal maximumSalary,
        String salaryCurrency,
        String canonicalUrl,
        String description
) {
}
