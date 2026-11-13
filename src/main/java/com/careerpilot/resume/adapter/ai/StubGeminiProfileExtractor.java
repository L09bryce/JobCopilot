package com.careerpilot.resume.adapter.ai;

import com.careerpilot.resume.application.ProfileExtractionResult;
import com.careerpilot.resume.application.ProfileExtractor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

@Component
@Profile("stub-ai")
public class StubGeminiProfileExtractor implements ProfileExtractor {
    @Override
    public ProfileExtractionResult extract(String documentText) {
        String firstLine = Arrays.stream(documentText.split("\\R"))
                .map(String::strip)
                .filter(line -> !line.isBlank())
                .findFirst()
                .orElse("Unknown candidate");
        String skills = Arrays.stream(documentText.split("\\R"))
                .map(String::strip)
                .filter(line -> line.toLowerCase().contains("skill"))
                .findFirst()
                .map(line -> line.replaceFirst("(?i)^skills?\\s*[:\\-]?\\s*", ""))
                .orElse("");
        String summary = Arrays.stream(documentText.split("\\R"))
                .map(String::strip)
                .filter(line -> line.length() > 40)
                .limit(3)
                .collect(Collectors.joining(" "));
        return new ProfileExtractionResult(firstLine, summary, skills);
    }
}
