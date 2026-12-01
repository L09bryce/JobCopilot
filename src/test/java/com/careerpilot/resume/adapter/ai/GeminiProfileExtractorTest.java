package com.careerpilot.resume.adapter.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.careerpilot.resume.application.ProfileExtractionResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeminiProfileExtractorTest {
    private final GeminiProfileExtractor extractor =
            new GeminiProfileExtractor(null, new GeminiProperties("test-key", "test-model"),
                    new ObjectMapper());

    @Test
    void parsesStructuredResumeFields() {
        ProfileExtractionResult result = extractor.parseResponse("""
                {
                  "fullName": "Jane Doe",
                  "role": "Backend Engineer",
                  "professionalSummary": "Experienced backend engineer.",
                  "workExperience": ["Engineer at Example Co (2020-2024)"],
                  "education": ["BSc Computer Science"],
                  "skills": ["Java", "Spring Boot", "PostgreSQL"]
                }
                """);

        assertEquals("Jane Doe", result.fullName());
        assertEquals("Backend Engineer", result.role());
        assertEquals("Experienced backend engineer.", result.professionalSummary());
        assertEquals(1, result.workExperience().size());
        assertEquals(1, result.education().size());
        assertEquals(3, result.skills().size());
    }

    @Test
    void rejectsMalformedModelJson() {
        assertThrows(IllegalStateException.class, () -> extractor.parseResponse("not json"));
    }

    @Test
    void rejectsFieldsThatCannotFitTheProfileSchema() {
        String response = """
                {
                  "fullName": "%s",
                  "role": "",
                  "professionalSummary": "",
                  "workExperience": [],
                  "education": [],
                  "skills": []
                }
                """.formatted("x".repeat(201));

        assertThrows(IllegalStateException.class, () -> extractor.parseResponse(response));
    }
}
