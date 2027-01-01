package com.coachhub.contracts.event;

import java.util.Objects;
import java.util.UUID;

public record UserStatusChangedEvent(UUID userId, boolean blocked, long revision) {

    public static final String BLOCKED = "user.blocked";
    public static final String UNBLOCKED = "user.unblocked";

    public UserStatusChangedEvent {
        Objects.requireNonNull(userId, "userId is required");
        if (revision < 1) {
            throw new IllegalArgumentException("Account revision must be positive");
        }
    }

    public String topic() {
        return blocked ? BLOCKED : UNBLOCKED;
    }
}
