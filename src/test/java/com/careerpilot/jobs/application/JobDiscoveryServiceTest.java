package com.careerpilot.jobs.application;

import com.careerpilot.jobs.domain.JobOpportunity;
import com.careerpilot.jobs.domain.JobSourceProvider;
import com.careerpilot.jobs.domain.StoredJobRecommendation;
import com.careerpilot.jobs.infrastructure.JobOpportunityRepository;
import com.careerpilot.jobs.infrastructure.StoredJobRecommendationRepository;
import com.careerpilot.resume.domain.ProfileApprovalStatus;
import com.careerpilot.resume.domain.ProfessionalProfile;
import com.careerpilot.resume.infrastructure.ProfessionalProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JobDiscoveryServiceTest {
    private final ProfessionalProfileRepository profileRepository = mock(ProfessionalProfileRepository.class);
    private final ApprovedCandidateProfileService candidateProfileService =
            new ApprovedCandidateProfileService(profileRepository);
    private final JobPageFetcher pageFetcher = mock(JobPageFetcher.class);
    private final JobPageAnalyzer analyzer = mock(JobPageAnalyzer.class);
    private final JobOpportunityRepository opportunityRepository = mock(JobOpportunityRepository.class);
    private final StoredJobRecommendationRepository recommendationRepository =
            mock(StoredJobRecommendationRepository.class);
    private final JobDiscoveryPersistence persistence =
            new JobDiscoveryPersistence(opportunityRepository, recommendationRepository);
    private final JobDiscoveryService service = new JobDiscoveryService(candidateProfileService, pageFetcher,
            analyzer, persistence, recommendationRepository);

    @Test
    void onlyRecommendsRoleRelevantJobsMeetingTheExact65PercentRequirementThreshold() {
        UUID userId = UUID.randomUUID();
        ProfessionalProfile profile = approvedProfile(userId);
        when(profileRepository.findFirstByUserIdAndApprovalStatusOrderByCreatedAtDesc(
                userId, ProfileApprovalStatus.APPROVED)).thenReturn(Optional.of(profile));
        when(pageFetcher.fetch(any())).thenReturn("jobs page text");
        when(analyzer.analyze(anyString(), any(), any())).thenReturn(List.of(
                listing("https://example.com/jobs/65", true, 13, 20),
                listing("https://example.com/jobs/64", true, 12, 20),
                listing("https://example.com/jobs/wrong-role", false, 20, 20)));
        when(opportunityRepository.findByCanonicalUrl(anyString())).thenReturn(Optional.empty());
        when(opportunityRepository.save(any(JobOpportunity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(recommendationRepository.findByUserIdAndOpportunityId(any(), any()))
                .thenReturn(Optional.empty());

        JobDiscoverySummary summary = service.discover(userId, "https://example.com/careers");

        assertEquals(new JobDiscoverySummary(3, 1, 2), summary);
        org.mockito.ArgumentCaptor<CandidateProfile> candidateCaptor =
                org.mockito.ArgumentCaptor.forClass(CandidateProfile.class);
        verify(analyzer).analyze(anyString(), any(), candidateCaptor.capture());
        assertEquals(new CandidateProfile("Backend Engineer", "Backend developer",
                List.of("Java", "Spring"), List.of("Engineer at Example"),
                List.of("BSc Computer Science")), candidateCaptor.getValue());
        org.mockito.ArgumentCaptor<StoredJobRecommendation> captor =
                org.mockito.ArgumentCaptor.forClass(StoredJobRecommendation.class);
        verify(recommendationRepository, org.mockito.Mockito.times(3)).save(captor.capture());
        List<StoredJobRecommendation> saved = captor.getAllValues();
        assertEquals(1, saved.stream().filter(StoredJobRecommendation::isRecommended).count());
        assertEquals(65, saved.get(0).getMatchPercentage());
        verify(profileRepository).findFirstByUserIdAndApprovalStatusOrderByCreatedAtDesc(
                userId, ProfileApprovalStatus.APPROVED);
    }

    @Test
    void requiresAnApprovedProfileBeforeFetchingThePage() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findFirstByUserIdAndApprovalStatusOrderByCreatedAtDesc(
                userId, ProfileApprovalStatus.APPROVED)).thenReturn(Optional.empty());

        assertThrows(JobProfileNotReadyException.class,
                () -> service.discover(userId, "https://example.com/careers"));

        verify(pageFetcher, never()).fetch(any());
    }

    @Test
    void doesNotCountGeminiEvidenceThatIsNotPresentInTheApprovedProfile() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findFirstByUserIdAndApprovalStatusOrderByCreatedAtDesc(
                userId, ProfileApprovalStatus.APPROVED))
                .thenReturn(Optional.of(approvedProfile(userId)));
        when(pageFetcher.fetch(any())).thenReturn("jobs page text");
        when(analyzer.analyze(anyString(), any(), any())).thenReturn(List.of(
                listing("https://example.com/jobs/fabricated", true, 13, 20,
                        "Unlisted qualification")));
        when(opportunityRepository.findByCanonicalUrl(anyString())).thenReturn(Optional.empty());
        when(opportunityRepository.save(any(JobOpportunity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(recommendationRepository.findByUserIdAndOpportunityId(any(), any()))
                .thenReturn(Optional.empty());

        JobDiscoverySummary summary = service.discover(userId, "https://example.com/careers");

        assertEquals(new JobDiscoverySummary(1, 0, 1), summary);
        org.mockito.ArgumentCaptor<StoredJobRecommendation> captor =
                org.mockito.ArgumentCaptor.forClass(StoredJobRecommendation.class);
        verify(recommendationRepository).save(captor.capture());
        assertEquals(0, captor.getValue().getMatchedRequirements());
        assertEquals(0, captor.getValue().getMatchPercentage());
    }

    private static ProfessionalProfile approvedProfile(UUID userId) {
        ProfessionalProfile profile = new ProfessionalProfile(userId, UUID.randomUUID(),
                "Candidate", "Backend Engineer", "Backend developer",
                List.of("Engineer at Example"), List.of("BSc Computer Science"),
                List.of("Java", "Spring"));
        profile.approve();
        return profile;
    }

    private static AnalyzedJobListing listing(String url, boolean roleRelevant,
                                               int matched, int total) {
        return listing(url, roleRelevant, matched, total, "Java");
    }

    private static AnalyzedJobListing listing(String url, boolean roleRelevant,
                                               int matched, int total, String evidence) {
        List<RequirementAssessment> requirements = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            requirements.add(new RequirementAssessment(RequirementCategory.SKILL, "Requirement " + i,
                    i < matched, i < matched ? evidence : ""));
        }
        return new AnalyzedJobListing("Backend Engineer", "Example", "Remote",
                url, "Job details", roleRelevant, "Role comparison", requirements);
    }
}
