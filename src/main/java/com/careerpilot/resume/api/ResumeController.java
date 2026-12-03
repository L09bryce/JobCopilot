package com.careerpilot.resume.api;

import com.careerpilot.resume.application.ResumeService;
import com.careerpilot.resume.application.ResumeUploadResult;
import com.careerpilot.resume.application.ProfileExtractionResult;
import com.careerpilot.resume.domain.ProfessionalProfile;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumeController {
    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResumeResponse upload(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestPart("file") @NotNull MultipartFile file) {
        ResumeUploadResult result = resumeService.uploadWithGemini(userId, file);
        return ResumeResponse.from(result);
    }

    @PostMapping(path = "/gemini-extraction-test",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileExtractionResult extractWithGeminiForTest(
            @RequestPart("file") @NotNull MultipartFile file) {
        return resumeService.extractWithGemini(file);
    }

    @PostMapping("/{profileId}/approve")
    public ProfileResponse approve(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID profileId) {
        return ProfileResponse.from(resumeService.approveProfile(userId, profileId));
    }

    public record ResumeResponse(UUID resumeId, String status, UUID profileId,
                                 String fullName, String role, String professionalSummary,
                                 List<String> workExperience, List<String> education,
                                 List<String> skills) {
        static ResumeResponse from(ResumeUploadResult result) {
            return new ResumeResponse(result.resume().getId(), result.resume().getStatus().name(),
                    result.profile().getId(), result.profile().getFullName(), result.profile().getRole(),
                    result.profile().getProfessionalSummary(), result.profile().getWorkExperience(),
                    result.profile().getEducation(), result.profile().getSkillEntries());
        }
    }

    public record ProfileResponse(UUID profileId, String fullName, String role,
                                  String professionalSummary, List<String> workExperience,
                                  List<String> education, List<String> skills,
                                  String approvalStatus) {
        static ProfileResponse from(ProfessionalProfile profile) {
            return new ProfileResponse(profile.getId(), profile.getFullName(), profile.getRole(),
                    profile.getProfessionalSummary(), profile.getWorkExperience(),
                    profile.getEducation(), profile.getSkillEntries(),
                    profile.getApprovalStatus().name());
        }
    }
}
