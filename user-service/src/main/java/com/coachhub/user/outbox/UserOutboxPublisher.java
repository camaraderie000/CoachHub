package com.coachhub.user.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class UserOutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(UserOutboxPublisher.class);
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;

    public UserOutboxPublisher(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka) {
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:2000}")
    public void publish() {
        for (int i = 0; i < 10; i++) {
            Optional<Message> next = reserve();
            if (next.isEmpty()) {
                return;
            }
            Message message = next.get();
            // The reservation statement commits before contacting Kafka.
            try {
                kafka.send(message.topic(), message.key(), message.payload()).get(20, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | RuntimeException failure) {
                log.warn("Publication deferred for event {}", message.id());
                jdbc.update("""
                        UPDATE outbox_event
                        SET locked_until = NULL, lock_token = NULL,
                            next_attempt_at = CURRENT_TIMESTAMP + INTERVAL '10 seconds'
                        WHERE event_id = ? AND lock_token = ? AND published_at IS NULL
                        """, message.id(), message.token());
                return;
            }

            int changed = jdbc.update("""
                    UPDATE outbox_event
                    SET published_at = CURRENT_TIMESTAMP, lock_token = NULL, locked_until = NULL
                    WHERE event_id = ? AND lock_token = ? AND published_at IS NULL
                    """, message.id(), message.token());
            if (changed != 1) {
                log.warn("Outbox lease expired for event {}", message.id());
                return;
            }
        }
    }

    private Optional<Message> reserve() {
        UUID token = UUID.randomUUID();
        return jdbc.query("""
                WITH candidate AS (
                    SELECT event_id FROM outbox_event
                    WHERE published_at IS NULL AND next_attempt_at <= CURRENT_TIMESTAMP
                      AND (locked_until IS NULL OR locked_until <= CURRENT_TIMESTAMP)
                    ORDER BY created_at, event_id
                    LIMIT 1 FOR UPDATE SKIP LOCKED
                )
                UPDATE outbox_event o SET lock_token = ?,
                    locked_until = CURRENT_TIMESTAMP + INTERVAL '60 seconds',
                    attempts = attempts + 1
                FROM candidate c WHERE o.event_id = c.event_id
                RETURNING o.event_id, o.topic, o.event_key, o.payload::text AS payload
                """, (rs, row) -> new Message(rs.getObject("event_id", UUID.class),
                rs.getString("topic"), rs.getString("event_key"), rs.getString("payload"), token),
                token).stream().findFirst();
    }

    private record Message(UUID id, String topic, String key, String payload, UUID token) {
        @Override
        public String toString() {
            return "OutboxMessage[" + id + "]";
        }
    }
}
