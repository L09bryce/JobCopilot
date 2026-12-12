package com.careerpilot.jobs.application;

import com.careerpilot.resume.domain.ProfileApprovalStatus;
import com.careerpilot.resume.domain.ProfessionalProfile;
import com.careerpilot.resume.infrastructure.ProfessionalProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ApprovedCandidateProfileService {
    private final ProfessionalProfileRepository profileRepository;

    public ApprovedCandidateProfileService(ProfessionalProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public CandidateProfile getForUser(UUID userId) {
        ProfessionalProfile profile = profileRepository
                .findFirstByUserIdAndApprovalStatusOrderByCreatedAtDesc(
                        userId, ProfileApprovalStatus.APPROVED)
                .orElseThrow(JobProfileNotReadyException::new);
        if (profile.getRole().isBlank()) {
            throw new JobProfileNotReadyException();
        }
        return new CandidateProfile(profile.getRole(), profile.getProfessionalSummary(),
                profile.getSkillEntries(), profile.getWorkExperience(), profile.getEducation());
    }
}
