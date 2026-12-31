package com.coachhub.coach.outbox;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class OutboxRepository {

    private final JdbcTemplate jdbcTemplate;

    private final int leaseSeconds;

    private final int retryDelaySeconds;

    public OutboxRepository(
            JdbcTemplate jdbcTemplate,
            @Value("${app.outbox.lease-seconds:60}")
            int leaseSeconds,
            @Value("${app.outbox.retry-delay-seconds:10}")
            int retryDelaySeconds
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.leaseSeconds = leaseSeconds;
        this.retryDelaySeconds = retryDelaySeconds;
    }

    public void insert(
            UUID eventId,
            String topic,
            String eventKey,
            String payload
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO outbox_event (
                    event_id,
                    topic,
                    event_key,
                    payload
                )
                VALUES (?, ?, ?, CAST(? AS JSONB))
                """,
                eventId,
                topic,
                eventKey,
                payload
        );
    }

    public Optional<OutboxEvent> claimNext() {

        UUID lockToken = UUID.randomUUID();

        return jdbcTemplate.query(
                """
                WITH candidate AS (
                    SELECT event_id
                    FROM outbox_event
                    WHERE published_at IS NULL
                      AND next_attempt_at <= CURRENT_TIMESTAMP
                      AND (
                          locked_until IS NULL
                          OR locked_until <= CURRENT_TIMESTAMP
                      )
                    ORDER BY created_at, event_id
                    LIMIT 1
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE outbox_event AS event
                SET lock_token = ?,
                    locked_until = CURRENT_TIMESTAMP
                        + (? * INTERVAL '1 second'),
                    attempts = event.attempts + 1
                FROM candidate
                WHERE event.event_id = candidate.event_id
                RETURNING
                    event.event_id,
                    event.topic,
                    event.event_key,
                    event.payload::text AS payload,
                    event.lock_token,
                    event.attempts
                """,
                (resultSet, rowNumber) -> new OutboxEvent(
                        resultSet.getObject(
                                "event_id",
                                UUID.class
                        ),
                        resultSet.getString("topic"),
                        resultSet.getString("event_key"),
                        resultSet.getString("payload"),
                        resultSet.getObject(
                                "lock_token",
                                UUID.class
                        ),
                        resultSet.getInt("attempts")
                ),
                lockToken,
                leaseSeconds
        ).stream().findFirst();
    }

    public boolean markPublished(OutboxEvent event) {

        int updated = jdbcTemplate.update(
                """
                UPDATE outbox_event
                SET published_at = CURRENT_TIMESTAMP,
                    lock_token = NULL,
                    locked_until = NULL
                WHERE event_id = ?
                  AND lock_token = ?
                  AND published_at IS NULL
                """,
                event.eventId(),
                event.lockToken()
        );

        return updated == 1;
    }

    public void scheduleRetry(OutboxEvent event) {

        jdbcTemplate.update(
                """
                UPDATE outbox_event
                SET next_attempt_at = CURRENT_TIMESTAMP
                        + (? * INTERVAL '1 second'),
                    lock_token = NULL,
                    locked_until = NULL
                WHERE event_id = ?
                  AND lock_token = ?
                  AND published_at IS NULL
                """,
                retryDelaySeconds,
                event.eventId(),
                event.lockToken()
        );
    }
}