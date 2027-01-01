package com.coachhub.user.event;

import java.util.UUID;

public record CoachVerificationNotice(UUID eventId, String email) {

    @Override
    public String toString() {
        return "CoachVerificationNotice[eventId=" + eventId + "]";
    }
}
