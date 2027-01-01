package com.coachhub.coach.kyc.admin.dto;

import com.coachhub.coach.kyc.dto.KycDocumentResponse;
import com.coachhub.coach.kyc.entity.KycApplication;
import com.coachhub.coach.kyc.entity.KycDocument;
import com.coachhub.coach.kyc.entity.KycStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminKycResponse(
        UUID id,
        UUID coachId,
        KycStatus status,
        UUID reviewerId,
        String rejectionReason,
        Instant createdAt,
        Instant submittedAt,
        Instant claimedAt,
        Instant reviewedAt,
        List<KycDocumentResponse> documents
) {
    public static AdminKycResponse from(KycApplication application, List<KycDocument> documents) {
        return new AdminKycResponse(
                application.getId(),
                application.getCoachId(),
                application.getStatus(),
                application.getReviewerId(),
                application.getRejectionReason(),
                application.getCreatedAt(),
                application.getSubmittedAt(),
                application.getClaimedAt(),
                application.getReviewedAt(),
                documents.stream().map(KycDocumentResponse::from).toList()
        );
    }
}
