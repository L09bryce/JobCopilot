package com.careerpilot.jobs.application;

public record RequirementAssessment(
        RequirementCategory category,
        String requirement,
        boolean met,
        String evidence
) {
}
