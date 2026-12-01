package com.careerpilot.resume.application;

import java.util.List;

public record ProfileExtractionResult(
        String fullName,
        String role,
        String professionalSummary,
        List<String> workExperience,
        List<String> education,
        List<String> skills
) {
    public ProfileExtractionResult {
        fullName = fullName == null ? "" : fullName;
        role = role == null ? "" : role;
        professionalSummary = professionalSummary == null ? "" : professionalSummary;
        workExperience = workExperience == null ? List.of() : List.copyOf(workExperience);
        education = education == null ? List.of() : List.copyOf(education);
        skills = skills == null ? List.of() : List.copyOf(skills);
    }

    public ProfileExtractionResult(String fullName, String professionalSummary, String skills) {
        this(fullName, "", professionalSummary, List.of(), List.of(),
                skills == null || skills.isBlank() ? List.of() :
                        List.of(skills.split("\\s*,\\s*")));
    }
}
