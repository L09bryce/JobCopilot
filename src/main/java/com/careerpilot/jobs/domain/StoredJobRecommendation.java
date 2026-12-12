package com.careerpilot.jobs.domain;

import com.careerpilot.jobs.application.AnalyzedJobListing;
import com.careerpilot.jobs.application.RequirementAssessment;
import com.careerpilot.jobs.application.RequirementCategory;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static jakarta.persistence.GenerationType.UUID;

@Entity
@Table(name = "job_recommendations", uniqueConstraints =
        @UniqueConstraint(name = "uk_job_recommendation_user_opportunity",
                columnNames = {"user_id", "opportunity_id"}))
public class StoredJobRecommendation {
    @Id
    @GeneratedValue(strategy = UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "opportunity_id", nullable = false)
    private JobOpportunity opportunity;

    @Column(nullable = false)
    private boolean roleRelevant;

    @Column(nullable = false, length = 2000)
    private String roleRationale = "";

    @Column(nullable = false)
    private int matchPercentage;

    @Column(nullable = false)
    private int matchedRequirements;

    @Column(nullable = false)
    private int totalRequirements;

    @Column(nullable = false)
    private boolean recommended;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_requirement_assessments",
            joinColumns = @JoinColumn(name = "recommendation_id"))
    @OrderColumn(name = "requirement_order")
    private List<RequirementEvidence> requirements = new ArrayList<>();

    @Column(nullable = false)
    private Instant assessedAt;

    @Version
    private Long version;

    protected StoredJobRecommendation() {
    }

    public StoredJobRecommendation(UUID userId, JobOpportunity opportunity,
                                   AnalyzedJobListing listing, int matchPercentage,
                                   int matchedRequirements, boolean recommended) {
        this.userId = userId;
        this.opportunity = opportunity;
        update(listing, matchPercentage, matchedRequirements, recommended);
    }

    public void update(AnalyzedJobListing listing, int percentage,
                       int matchedCount, boolean isRecommended) {
        roleRelevant = listing.roleRelevant();
        roleRationale = listing.roleRationale();
        matchPercentage = percentage;
        matchedRequirements = matchedCount;
        totalRequirements = listing.requirements().size();
        recommended = isRecommended;
        requirements = listing.requirements().stream()
                .map(RequirementEvidence::from)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        assessedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public JobOpportunity getOpportunity() {
        return opportunity;
    }

    public boolean isRoleRelevant() {
        return roleRelevant;
    }

    public String getRoleRationale() {
        return roleRationale;
    }

    public int getMatchPercentage() {
        return matchPercentage;
    }

    public int getMatchedRequirements() {
        return matchedRequirements;
    }

    public int getTotalRequirements() {
        return totalRequirements;
    }

    public boolean isRecommended() {
        return recommended;
    }

    public List<RequirementAssessment> getRequirements() {
        return requirements.stream().map(RequirementEvidence::toAssessment).toList();
    }

    @Embeddable
    public static class RequirementEvidence {
        @Column(name = "category", nullable = false, length = 32)
        @Enumerated(EnumType.STRING)
        private RequirementCategory category;

        @Column(name = "requirement_text", nullable = false, length = 1000)
        private String requirement;

        @Column(name = "is_met", nullable = false)
        private boolean met;

        @Column(name = "evidence", nullable = false, length = 2000)
        private String evidence;

        protected RequirementEvidence() {
        }

        private static RequirementEvidence from(RequirementAssessment assessment) {
            RequirementEvidence evidence = new RequirementEvidence();
            evidence.category = assessment.category();
            evidence.requirement = assessment.requirement();
            evidence.met = assessment.met();
            evidence.evidence = assessment.evidence();
            return evidence;
        }

        private RequirementAssessment toAssessment() {
            return new RequirementAssessment(category, requirement, met, evidence);
        }
    }
}
