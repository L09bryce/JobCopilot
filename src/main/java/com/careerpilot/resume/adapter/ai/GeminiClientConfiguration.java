package com.careerpilot.resume.adapter.ai;

import com.google.genai.Client;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("gemini")
@EnableConfigurationProperties(GeminiProperties.class)
public class GeminiClientConfiguration {
    @Bean(destroyMethod = "close")
    Client geminiClient(GeminiProperties properties) {
        return Client.builder()
                .apiKey(properties.apiKey())
                .build();
    }
}
