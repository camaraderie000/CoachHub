package com.coachhub.user.admin;

import com.coachhub.user.account.entity.UserStatus;

import java.util.UUID;

public record AccountModerationResult(
        UUID userId,
        UserStatus status,
        long revision,
        int revokedSessions,
        UUID eventId
) {
}
