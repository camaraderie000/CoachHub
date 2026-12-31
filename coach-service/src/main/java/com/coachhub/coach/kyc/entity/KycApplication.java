package com.coachhub.coach.kyc.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "kyc_applications")
public class KycApplication {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "coach_id", nullable = false, updatable = false)
    private UUID coachId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private KycStatus status;

    @Column(name = "reviewer_id")
    private UUID reviewerId;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected KycApplication() {
    }

    public static KycApplication create(
            UUID coachId,
            Instant now
    ) {
        KycApplication application = new KycApplication();

        application.id = UUID.randomUUID();
        application.coachId = coachId;
        application.status = KycStatus.DRAFT;
        application.createdAt = now;
        application.updatedAt = now;

        return application;
    }

    public boolean isDraft() {
        return status == KycStatus.DRAFT;
    }

    public void submit(Instant now) {

        if (!isDraft()) {
            throw new IllegalStateException(
                    "Only a draft application can be submitted"
            );
        }

        this.status = KycStatus.PENDING;
        this.submittedAt = now;
        this.updatedAt = now;
    }

    public void documentAdded(Instant now) {

        if (!isDraft()) {
            throw new IllegalStateException(
                    "Documents can only be added to a draft"
            );
        }

        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCoachId() {
        return coachId;
    }

    public KycStatus getStatus() {
        return status;
    }

    public UUID getReviewerId() {
        return reviewerId;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}