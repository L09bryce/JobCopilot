package com.careerpilot.resume.adapter.ai;

import com.careerpilot.resume.application.ProfileExtractionResult;
import com.careerpilot.resume.application.ProfileExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
@Profile("stub-ai")
public class StubGeminiProfileExtractor implements ProfileExtractor {
    private static final Logger logger = LoggerFactory.getLogger(StubGeminiProfileExtractor.class);

    @Override
    public ProfileExtractionResult extract(String documentText) {
        List<String> lines = Arrays.asList(documentText.split("\\R"));
        String firstLine = lines.stream()
                .map(String::strip)
                .filter(line -> !line.isBlank())
                .findFirst()
                .orElse("Unknown candidate");
        String skills = extractSkills(lines);
        String summary = lines.stream()
                .map(String::strip)
                .filter(line -> line.length() > 40)
                .limit(3)
                .collect(Collectors.joining(" "));
        ProfileExtractionResult result = new ProfileExtractionResult(firstLine, summary, skills);
        logger.info("Resume profile extracted using stub-ai");
        return result;
    }

    private String extractSkills(List<String> lines) {
        StringBuilder skills = new StringBuilder();
        boolean inSkillsSection = false;

        for (String line : lines) {
            String content = line.strip();
            if (!inSkillsSection) {
                if (content.matches("(?i)^(?:technical\\s+)?skills(?:\\s*[:\\-].*)?$")) {
                    inSkillsSection = true;
                    content = content.replaceFirst("(?i)^(?:technical\\s+)?skills\\s*[:\\-]?\\s*", "");
                } else {
                    continue;
                }
            } else if (isSectionHeading(content)) {
                break;
            }

            content = content.replaceFirst("^[•*▪\\-]\\s*", "").strip();
            if (!content.isBlank()) {
                if (!skills.isEmpty()) {
                    skills.append(", ");
                }
                skills.append(content);
            }
        }

        return skills.toString();
    }

    private boolean isSectionHeading(String line) {
        String heading = line.replaceFirst(":$", "").strip().toLowerCase();
        return switch (heading) {
            case "professional summary", "summary", "profile", "objective",
                    "experience", "professional experience", "work experience",
                    "employment history", "education", "certifications",
                    "projects", "languages", "references" -> true;
            default -> false;
        };
    }
}
