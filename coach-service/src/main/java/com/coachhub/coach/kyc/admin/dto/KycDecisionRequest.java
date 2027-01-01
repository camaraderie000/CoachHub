package com.coachhub.coach.kyc.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KycDecisionRequest(
        @NotNull KycDecision decision,
        @Size(max = 1000) String rejectionReason
) {
}
