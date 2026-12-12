package com.careerpilot.jobs.application;

import java.util.List;

public record CandidateProfile(
        String role,
        String professionalSummary,
        List<String> skills,
        List<String> workExperience,
        List<String> education
) {
    public CandidateProfile {
        skills = List.copyOf(skills);
        workExperience = List.copyOf(workExperience);
        education = List.copyOf(education);
    }
}
