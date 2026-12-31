package com.coachhub.coach.kyc.dto;

import com.coachhub.coach.kyc.entity.KycApplication;
import com.coachhub.coach.kyc.entity.KycDocument;
import com.coachhub.coach.kyc.entity.KycStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record KycApplicationResponse(

        UUID id,

        KycStatus status,

        String rejectionReason,

        Instant createdAt,

        Instant updatedAt,

        Instant submittedAt,

        Instant reviewedAt,

        List<KycDocumentResponse> documents

) {

    public static KycApplicationResponse from(
            KycApplication application,
            List<KycDocument> documents
    ) {
        return new KycApplicationResponse(
                application.getId(),
                application.getStatus(),
                application.getRejectionReason(),
                application.getCreatedAt(),
                application.getUpdatedAt(),
                application.getSubmittedAt(),
                application.getReviewedAt(),
                documents.stream()
                        .map(KycDocumentResponse::from)
                        .toList()
        );
    }

    public static KycApplicationResponse notSubmitted() {
        return new KycApplicationResponse(
                null,
                KycStatus.NOT_SUBMITTED,
                null,
                null,
                null,
                null,
                null,
                List.of()
        );
    }
}