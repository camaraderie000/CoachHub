package com.coachhub.user.account.dto;

import java.util.UUID;

public record PublicUserResponse(
        UUID userId,
        String displayName,
        boolean active,
        long moderationRevision

) {
}
