package com.careerpilot.resume.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

    @Column(length = 200)
    private String role;

    @ElementCollection
    @CollectionTable(name = "profile_work_experience",
            joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "experience", nullable = false, length = 4000)
    @OrderColumn(name = "experience_order")
    private List<String> workExperience = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "profile_education",
            joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "education", nullable = false, length = 2000)
    @OrderColumn(name = "education_order")
    private List<String> education = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "profile_skill_entries",
            joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "skill", nullable = false, length = 200)
    @OrderColumn(name = "skill_order")
    private List<String> skillEntries = new ArrayList<>();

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
        this(userId, resumeId, fullName, "", professionalSummary,
                List.of(), List.of(), skills == null || skills.isBlank() ? List.of() :
                        List.of(skills.split("\\s*,\\s*")));
    }

    public ProfessionalProfile(UUID userId, UUID resumeId, String fullName, String role,
                               String professionalSummary, List<String> workExperience,
                               List<String> education, List<String> skills) {
        this.userId = userId;
        this.resumeId = resumeId;
        this.fullName = fullName;
        this.professionalSummary = professionalSummary;
        this.role = role;
        this.workExperience = new ArrayList<>(workExperience);
        this.education = new ArrayList<>(education);
        this.skillEntries = new ArrayList<>(skills);
        this.skills = String.join(", ", skills);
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

    public String getRole() {
        return role == null ? "" : role;
    }

    public List<String> getWorkExperience() {
        return List.copyOf(workExperience);
    }

    public List<String> getEducation() {
        return List.copyOf(education);
    }

    public List<String> getSkillEntries() {
        if (skillEntries.isEmpty() && skills != null && !skills.isBlank()) {
            return List.of(skills.split("\\s*,\\s*"));
        }
        return List.copyOf(skillEntries);
    }

    public ProfileApprovalStatus getApprovalStatus() {
        return approvalStatus;
    }

    public void approve() {
        approvalStatus = ProfileApprovalStatus.APPROVED;
    }
}
