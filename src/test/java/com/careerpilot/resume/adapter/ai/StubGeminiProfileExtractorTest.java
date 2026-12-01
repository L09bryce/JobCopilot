package com.careerpilot.resume.adapter.ai;

import com.careerpilot.resume.application.ProfileExtractionResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StubGeminiProfileExtractorTest {
    private final StubGeminiProfileExtractor extractor = new StubGeminiProfileExtractor();

    @Test
    void extractsAllSkillsOnlyFromSkillsSection() {
        String resume = """
                Jane Doe
                PROFESSIONAL SUMMARY
                A skilled developer experienced in Java and Spring Boot.

                SKILLS
                Java
                Spring Boot
                SQL, Docker

                PROFESSIONAL EXPERIENCE
                Senior developer
                """;

        ProfileExtractionResult result = extractor.extract(resume);

        assertEquals(List.of("Java", "Spring Boot", "SQL", "Docker"), result.skills());
    }

    @Test
    void extractsSkillsWrittenOnHeadingLine() {
        ProfileExtractionResult result = extractor.extract(
                "Jane Doe\nSkills: Java, Spring\nExperience\nSenior developer");

        assertEquals(List.of("Java", "Spring"), result.skills());
    }
}
