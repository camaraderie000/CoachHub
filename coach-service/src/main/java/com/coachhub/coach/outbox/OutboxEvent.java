package com.coachhub.coach.outbox;

import java.util.UUID;

public record OutboxEvent(
        UUID eventId,
        String topic,
        String eventKey,
        String payload,
        UUID lockToken,
        int attempts
) {
    @Override
    public String toString() {
        return "OutboxEvent[eventId=" + eventId
                + ", topic=" + topic + "]";
    }
}