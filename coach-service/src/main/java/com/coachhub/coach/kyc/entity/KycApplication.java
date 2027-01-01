package com.coachhub.coach.kyc.entity;

import com.coachhub.coach.kyc.exception.KycErrorCode;
import com.coachhub.coach.kyc.exception.KycException;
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

    public static KycApplication create(UUID coachId, Instant now) {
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

    public boolean isUnderReview() {
        return status == KycStatus.UNDER_REVIEW;
    }

    public boolean isAssignedTo(UUID administratorId) {
        return reviewerId != null && reviewerId.equals(administratorId);
    }

    public void submit(Instant now) {
        requireDraft();
        status = KycStatus.PENDING;
        submittedAt = now;
        updatedAt = now;
    }

    public void documentAdded(Instant now) {
        requireDraft();
        updatedAt = now;
    }

    public void claim(UUID administratorId, Instant now) {
        if (status != KycStatus.PENDING) {
            throw new KycException(KycErrorCode.KYC_APPLICATION_NOT_PENDING);
        }
        status = KycStatus.UNDER_REVIEW;
        reviewerId = administratorId;
        claimedAt = now;
        updatedAt = now;
    }

    public void approve(UUID administratorId, Instant now) {
        requireAssignedReviewer(administratorId);
        status = KycStatus.APPROVED;
        rejectionReason = null;
        reviewedAt = now;
        updatedAt = now;
    }

    public void reject(UUID administratorId, String reason, Instant now) {
        requireAssignedReviewer(administratorId);
        if (reason == null || reason.isBlank() || reason.strip().length() > 1000) {
            throw new KycException(KycErrorCode.KYC_INVALID_REJECTION_REASON);
        }
        status = KycStatus.REJECTED;
        rejectionReason = reason.strip();
        reviewedAt = now;
        updatedAt = now;
    }

    private void requireDraft() {
        if (!isDraft()) {
            throw new KycException(KycErrorCode.KYC_APPLICATION_NOT_DRAFT);
        }
    }

    private void requireAssignedReviewer(UUID administratorId) {
        if (!isUnderReview()) {
            throw new KycException(KycErrorCode.KYC_APPLICATION_NOT_UNDER_REVIEW);
        }
        if (!isAssignedTo(administratorId)) {
            throw new KycException(KycErrorCode.KYC_REVIEWER_ACCESS_DENIED);
        }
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
