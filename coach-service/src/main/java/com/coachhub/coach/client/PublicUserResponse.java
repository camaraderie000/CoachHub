package com.coachhub.coach.client;

import java.util.UUID;

public record PublicUserResponse(
        UUID userId,
        String displayName,
        boolean active,
        long moderationRevision
) {
}
