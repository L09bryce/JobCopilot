package com.careerpilot.resume.adapter.ai;

import com.google.genai.Client;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiClientConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(GeminiClientConfiguration.class);

    @Test
    void createsGeminiClientWhenRequiredConfigurationIsPresent() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=gemini",
                        "careerpilot.gemini.api-key=test-key",
                        "careerpilot.gemini.model=gemini-3.5-flash-lite")
                .run(context -> assertNotNull(context.getBean(Client.class)));
    }

    @Test
    void refusesToStartWithoutApiKey() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=gemini",
                        "careerpilot.gemini.model=gemini-3.5-flash-lite")
                .run(context -> assertTrue(context.getStartupFailure() != null));
    }
}
