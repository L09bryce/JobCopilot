package com.careerpilot.resume.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

import static jakarta.persistence.GenerationType.UUID;

@Entity
@Table(name = "professional_profiles")
public class ProfessionalProfile {

    @Id
    @GeneratedValue(strategy = UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID resumeId;

    @Column(nullable = false, length = 200)
    private String fullName;

    @Column(nullable = false, length = 2000)
    private String professionalSummary;

    @Column(nullable = false, length = 4000)
    private String skills;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ProfileApprovalStatus approvalStatus;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private Long version;

    protected ProfessionalProfile() {
    }

    public ProfessionalProfile(UUID userId, UUID resumeId, String fullName,
                               String professionalSummary, String skills) {
        this.userId = userId;
        this.resumeId = resumeId;
        this.fullName = fullName;
        this.professionalSummary = professionalSummary;
        this.skills = skills;
        this.approvalStatus = ProfileApprovalStatus.DRAFT;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getResumeId() {
        return resumeId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getProfessionalSummary() {
        return professionalSummary;
    }

    public String getSkills() {
        return skills;
    }

    public ProfileApprovalStatus getApprovalStatus() {
        return approvalStatus;
    }

    public void approve() {
        approvalStatus = ProfileApprovalStatus.APPROVED;
    }
}
