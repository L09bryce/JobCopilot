package com.careerpilot.jobs.application;

import com.careerpilot.jobs.domain.JobOpportunity;
import com.careerpilot.jobs.domain.JobListing;
import com.careerpilot.jobs.domain.JobSourceProvider;
import com.careerpilot.jobs.domain.StoredJobRecommendation;
import com.careerpilot.jobs.infrastructure.StoredJobRecommendationRepository;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

@Service
public class JobDiscoveryService {
    public static final int RECOMMENDATION_THRESHOLD = 65;

    private final ApprovedCandidateProfileService candidateProfileService;
    private final JobPageFetcher pageFetcher;
    private final JobPageAnalyzer pageAnalyzer;
    private final JobDiscoveryPersistence persistence;
    private final StoredJobRecommendationRepository recommendationRepository;

    public JobDiscoveryService(ApprovedCandidateProfileService candidateProfileService,
                               JobPageFetcher pageFetcher,
                               JobPageAnalyzer pageAnalyzer,
                               JobDiscoveryPersistence persistence,
                               StoredJobRecommendationRepository recommendationRepository) {
        this.candidateProfileService = candidateProfileService;
        this.pageFetcher = pageFetcher;
        this.pageAnalyzer = pageAnalyzer;
        this.persistence = persistence;
        this.recommendationRepository = recommendationRepository;
    }


    public JobDiscoverySummary discover(UUID userId, String submittedUrl) {
        //create a candidate profile for the user
        CandidateProfile candidate = candidateProfileService.getForUser(userId);
        URI sourceUrl;
        try {
            sourceUrl = URI.create(submittedUrl);
        } catch (IllegalArgumentException ex) {
            throw new JobPageFetchException("Job page URL is invalid", ex);
        }
        String pageText = pageFetcher.fetch(sourceUrl);
        List<AnalyzedJobListing> extracted = pageAnalyzer.analyze(pageText, sourceUrl, candidate);

//create a LinkedHashMap to store unique job listings based on their canonical URL
        LinkedHashMap<String, AnalyzedJobListing> uniqueListings = new LinkedHashMap<>();
        for (AnalyzedJobListing listing : extracted) {
            String canonicalUrl = canonicalListingUrl(sourceUrl, listing.url());
            uniqueListings.putIfAbsent(canonicalUrl, validateEvidence(listing, candidate));
        }
//create a variable to keep track of the number of recommended job listings
        int recommended = 0;
        for (var entry : uniqueListings.entrySet()) {
            AnalyzedJobListing listing = entry.getValue();
            int matched = (int) listing.requirements().stream()
                    .filter(RequirementAssessment::met)
                    .count();
            int total = listing.requirements().size();
            int percentage = total == 0 ? 0 : matched * 100 / total;
            boolean eligible = listing.roleRelevant() && total > 0
                    && matched * 100 >= RECOMMENDATION_THRESHOLD * total;
            persistence.save(userId, listing, entry.getKey(), percentage, matched, eligible);
            if (eligible) {
                recommended++;
            }
        }
        return new JobDiscoverySummary(uniqueListings.size(), recommended,
                uniqueListings.size() - recommended);
    }

    public List<JobRecommendationResult> getRecommendations(UUID userId) {
        return recommendationRepository
                .findAllByUserIdAndRecommendedTrueOrderByMatchPercentageDescAssessedAtDesc(userId)
                .stream()
                .map(this::toResult)
                .toList();
    }

    private JobRecommendationResult toResult(StoredJobRecommendation recommendation) {
        JobOpportunity opportunity = recommendation.getOpportunity();
        return new JobRecommendationResult(recommendation.getId(), opportunity.getId(),
                opportunity.getTitle(), opportunity.getEmployer(), opportunity.getLocation(),
                opportunity.getCanonicalUrl(), recommendation.isRoleRelevant(),
                recommendation.getRoleRationale(), recommendation.getMatchPercentage(),
                recommendation.getMatchedRequirements(), recommendation.getTotalRequirements(),
                recommendation.isRecommended(), recommendation.getRequirements());
    }

    private AnalyzedJobListing validateEvidence(AnalyzedJobListing listing, CandidateProfile profile) {
        List<RequirementAssessment> checkedRequirements = listing.requirements().stream()
                .map(requirement -> {
                    boolean supported = requirement.met()
                            && hasProfileEvidence(requirement.evidence(), profile);
                    return new RequirementAssessment(requirement.category(), requirement.requirement(),
                            supported, supported ? requirement.evidence() : "");
                })
                .toList();
        return new AnalyzedJobListing(listing.title(), listing.employer(), listing.location(),
                listing.url(), listing.description(), listing.roleRelevant(),
                listing.roleRationale(), checkedRequirements);
    }

    private boolean hasProfileEvidence(String evidence, CandidateProfile profile) {
        if (evidence == null || evidence.isBlank()) {
            return false;
        }
        String normalizedEvidence = normalize(evidence);
        return java.util.stream.Stream.of(profile.role(), profile.professionalSummary())
                .filter(value -> value != null && !value.isBlank())
                .map(JobDiscoveryService::normalize)
                .anyMatch(value -> value.contains(normalizedEvidence))
                || java.util.stream.Stream.of(profile.skills(), profile.workExperience(), profile.education())
                .flatMap(List::stream)
                .filter(value -> value != null && !value.isBlank())
                .map(JobDiscoveryService::normalize)
                .anyMatch(value -> value.contains(normalizedEvidence));
    }

    //The method normalizes a given string by converting it to lowercase, replacing multiple whitespace characters
    // with a single space, and trimming leading and trailing whitespace.
    private static String normalize(String value) {
        return value.toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    //The method returns the String representation of the canonical URL for a job listing, given the source URL and the
    // extracted URL from the job page. It performs validation checks to ensure that the extracted URL is valid, resolves
    // it against the source URL, and normalizes it. If any validation fails, it throws a JobPageFetchException with an appropriate message.
    private String canonicalListingUrl(URI sourceUrl, String extractedUrl) {
        if (extractedUrl == null || extractedUrl.isBlank() || extractedUrl.length() > 2048) {
            throw new JobPageFetchException("Gemini returned an invalid listing URL");
        }
        URI resolved;
        try {
            resolved = sourceUrl.resolve(URI.create(extractedUrl)).normalize();
        } catch (IllegalArgumentException ex) {
            throw new JobPageFetchException("Gemini returned an invalid listing URL", ex);
        }
        String scheme = resolved.getScheme();
        if (scheme == null || resolved.getHost() == null || resolved.getUserInfo() != null
                || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new JobPageFetchException("Gemini returned a non-HTTP job listing URL");
        }
        URI withoutFragment = URI.create(resolved.toASCIIString().split("#", 2)[0]);
        String canonical = withoutFragment.toASCIIString();
        if (canonical.length() > 2048) {
            throw new JobPageFetchException("Gemini returned an oversized listing URL");
        }
        return canonical;
    }
}
