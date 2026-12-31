package com.coachhub.contracts.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record EventEnvelope<T>(
        UUID eventId,
        String eventType,
        int version,
        Instant occurredAt,
        String requestId,
        T data
) {
    public EventEnvelope {

        Objects.requireNonNull(eventId, "eventId is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
        Objects.requireNonNull(data, "data is required");

        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException(
                    "eventType is required"
            );
        }

        if (version < 1) {
            throw new IllegalArgumentException(
                    "Invalid event version"
            );
        }

        if (requestId == null
                || !requestId.matches("[a-zA-Z0-9._-]{1,128}")) {
            throw new IllegalArgumentException(
                    "Invalid requestId"
            );
        }
    }

    public static <T> EventEnvelope<T> create(
            String eventType,
            Instant occurredAt,
            String requestId,
            T data
    ) {
        return new EventEnvelope<>(
                UUID.randomUUID(),
                eventType,
                1,
                occurredAt,
                requestId,
                data
        );
    }
}