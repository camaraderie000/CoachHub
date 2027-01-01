package com.coachhub.coach.kyc.admin.dto;

import java.util.List;

public record KycQueueResponse(
        List<KycQueueItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
