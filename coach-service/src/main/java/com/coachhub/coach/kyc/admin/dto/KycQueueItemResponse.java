package com.coachhub.coach.kyc.admin.dto;

import com.coachhub.coach.kyc.entity.KycApplication;
import com.coachhub.coach.kyc.entity.KycStatus;

import java.time.Instant;
import java.util.UUID;

public record KycQueueItemResponse(
        UUID id,
        UUID coachId,
        KycStatus status,
        UUID reviewerId,
        Instant submittedAt,
        Instant claimedAt
) {
    public static KycQueueItemResponse from(KycApplication application) {
        return new KycQueueItemResponse(
                application.getId(), application.getCoachId(), application.getStatus(),
                application.getReviewerId(), application.getSubmittedAt(), application.getClaimedAt()
        );
    }
}
