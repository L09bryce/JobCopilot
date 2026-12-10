package com.careerpilot.resume.application;

import com.careerpilot.resume.domain.ProfessionalProfile;
import com.careerpilot.resume.domain.ProfileApprovalStatus;
import com.careerpilot.resume.domain.Resume;
import com.careerpilot.resume.domain.ResumeStatus;
import com.careerpilot.resume.infrastructure.ProfessionalProfileRepository;
import com.careerpilot.resume.infrastructure.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

class ResumeServiceTest {
    private final ResumeRepository resumeRepository = mock(ResumeRepository.class);
    private final ProfessionalProfileRepository profileRepository = mock(ProfessionalProfileRepository.class);
    private final ObjectStorage objectStorage = mock(ObjectStorage.class);
    private final DocumentTextExtractor textExtractor = mock(DocumentTextExtractor.class);
    private final ProfileExtractionResult extractedProfile = new ProfileExtractionResult(
            "Candidate", "Backend engineer", "Experienced engineer", java.util.List.of(),
            java.util.List.of(), java.util.List.of("Java", "Spring"));
    private final AtomicReference<String> geminiInput = new AtomicReference<>();
    private final GeminiProfileExtraction geminiProfileExtraction = text -> {
        geminiInput.set(text);
        return extractedProfile;
    };
    private final ResumeService service = new ResumeService(resumeRepository, profileRepository,
            objectStorage, textExtractor, geminiProfileExtraction);

    @Test
    void rejectsUnsupportedMediaTypeBeforePersisting() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.txt", "text/plain", "not a resume".getBytes());

        assertThrows(InvalidResumeException.class,
                () -> service.uploadWithGemini(UUID.randomUUID(), file));

        verify(objectStorage, never()).put(any(), any(), any(Long.class), any());
        verify(resumeRepository, never()).save(any(Resume.class));
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", new byte[0]);

        assertThrows(InvalidResumeException.class,
                () -> service.uploadWithGemini(UUID.randomUUID(), file));
    }

    @Test
    void storesAndCreatesDraftProfileFromExtractedText() {
        UUID userId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", "Candidate\nSkills: Java, Spring".getBytes());
        when(textExtractor.extract(any(), anyString())).thenReturn("Candidate\nSkills: Java, Spring");
        when(resumeRepository.save(any(Resume.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(profileRepository.save(any(ProfessionalProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResumeUploadResult result = service.uploadWithGemini(userId, file);

        verify(objectStorage).put(anyString(), any(), any(Long.class), anyString());
        verify(profileRepository).save(any(ProfessionalProfile.class));
        verify(resumeRepository).save(any(Resume.class));
        assertEquals("Candidate\nSkills: Java, Spring", geminiInput.get());
        assertEquals(extractedProfile.fullName(), result.profile().getFullName());
        org.junit.jupiter.api.Assertions.assertEquals(ResumeStatus.ANALYZED,
                result.resume().getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(ProfileApprovalStatus.DRAFT,
                result.profile().getApprovalStatus());
    }

    @Test
    void extractsResumeWithGeminiWithoutChangingUploadFlow() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", "resume bytes".getBytes());
        when(textExtractor.extract(any(), anyString())).thenReturn("Extracted resume text");

        ProfileExtractionResult actual = service.extractWithGemini(file);

        assertEquals(extractedProfile, actual);
        assertEquals("Extracted resume text", geminiInput.get());
        verify(objectStorage, never()).put(any(), any(), any(Long.class), any());
        verify(resumeRepository, never()).save(any(Resume.class));
        verify(profileRepository, never()).save(any(ProfessionalProfile.class));
    }

    @Test
    void approvesProfileAndReturnsItsCollections() {
        UUID userId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        ProfessionalProfile profile = new ProfessionalProfile(userId, UUID.randomUUID(),
                "Candidate", "Backend engineer", "Experienced engineer",
                java.util.List.of("Engineer"), java.util.List.of("Degree"),
                java.util.List.of("Java"));
        when(profileRepository.findByIdAndUserId(profileId, userId)).thenReturn(Optional.of(profile));

        ProfessionalProfile approved = service.approveProfile(userId, profileId);

        assertEquals(ProfileApprovalStatus.APPROVED, approved.getApprovalStatus());
        assertEquals(java.util.List.of("Engineer"), approved.getWorkExperience());
        assertEquals(java.util.List.of("Degree"), approved.getEducation());
        assertEquals(java.util.List.of("Java"), approved.getSkillEntries());
    }
}
