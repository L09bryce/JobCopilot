package com.careerpilot.jobs.adapter.ai;

import com.careerpilot.resume.adapter.ai.GeminiProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeminiJobPageAnalyzerTest {
    private final GeminiJobPageAnalyzer analyzer =
            new GeminiJobPageAnalyzer(null, new GeminiProperties("test-key", "test-model"),
                    new ObjectMapper());

    @Test
    void parsesJobAndEvidenceBasedRequirementAssessments() {
        var jobs = analyzer.parseResponse("""
                {
                  "jobs": [{
                    "title": "Backend Engineer",
                    "employer": "Example",
                    "location": "Remote",
                    "url": "https://example.com/jobs/backend",
                    "description": "Build Java services",
                    "roleRelevant": true,
                    "roleRationale": "Matches the target role",
                    "requirements": [{
                      "category": "SKILL",
                      "requirement": "Java experience",
                      "met": true,
                      "evidence": "Java"
                    }]
                  }]
                }
                """);

        assertEquals(1, jobs.size());
        assertEquals("Backend Engineer", jobs.get(0).title());
        assertEquals("SKILL", jobs.get(0).requirements().get(0).category().name());
        assertEquals("Java", jobs.get(0).requirements().get(0).evidence());
    }

    @Test
    void rejectsMetRequirementsWithoutProfileEvidence() {
        assertThrows(IllegalStateException.class, () -> analyzer.parseResponse("""
                {
                  "jobs": [{
                    "title": "Backend Engineer", "employer": "", "location": "",
                    "url": "https://example.com/jobs/1", "description": "",
                    "roleRelevant": true, "roleRationale": "Matches",
                    "requirements": [{
                      "category": "SKILL", "requirement": "Java",
                      "met": true, "evidence": ""
                    }]
                  }]
                }
                """));
    }
}
