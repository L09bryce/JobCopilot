package com.careerpilot.resume.infrastructure;

import com.careerpilot.resume.domain.ProfessionalProfile;
import com.careerpilot.resume.domain.ProfileApprovalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProfessionalProfileRepository extends JpaRepository<ProfessionalProfile, UUID> {
    Optional<ProfessionalProfile> findByIdAndUserId(UUID id, UUID userId);

    Optional<ProfessionalProfile> findFirstByUserIdAndApprovalStatusOrderByCreatedAtDesc(
            UUID userId, ProfileApprovalStatus approvalStatus);
}
