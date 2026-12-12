package com.careerpilot.jobs.api;

import com.careerpilot.jobs.application.JobDiscoverySummary;
import com.careerpilot.jobs.application.JobRecommendationResult;
import com.careerpilot.jobs.application.JobDiscoveryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/jobs")
public class JobController {
    private final JobDiscoveryService discoveryService;

    public JobController(JobDiscoveryService discoveryService) {
        this.discoveryService = discoveryService;
    }

    @PostMapping("/discover")
    public JobDiscoverySummary discover(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody JobDiscoveryRequest request) {
        return discoveryService.discover(userId, request.sourceUrl());
    }

    @GetMapping
    public List<JobRecommendationResult> recommendations(
            @RequestHeader("X-User-Id") UUID userId) {
        return discoveryService.getRecommendations(userId);
    }

    public record JobDiscoveryRequest(
            @NotBlank @URL(protocol = "") @Size(max = 2048) String sourceUrl,
            @AssertTrue(message = "Confirm that automated access is permitted by the site")
            boolean termsConfirmed
    ) {
    }
}
