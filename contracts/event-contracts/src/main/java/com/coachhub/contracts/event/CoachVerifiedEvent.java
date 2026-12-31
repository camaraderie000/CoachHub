package com.coachhub.contracts.event;

import java.util.Objects;
import java.util.UUID;

public record CoachVerifiedEvent(
        UUID coachId,
        UUID userId
) {
    public CoachVerifiedEvent {

        Objects.requireNonNull(
                coachId,
                "coachId is required"
        );

        Objects.requireNonNull(
                userId,
                "userId is required"
        );
    }
}