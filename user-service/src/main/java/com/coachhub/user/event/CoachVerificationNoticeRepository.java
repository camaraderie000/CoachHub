package com.coachhub.user.event;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class CoachVerificationNoticeRepository {

    private final JdbcTemplate jdbcTemplate;

    public CoachVerificationNoticeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void create(UUID eventId, UUID coachId, UUID userId) {
        jdbcTemplate.update(
                """
                INSERT INTO coach_verification_notice (event_id, coach_id, user_id)
                VALUES (?, ?, ?)
                """, eventId, coachId, userId
        );
    }

    public Optional<CoachVerificationNotice> findNextForUpdate() {
        return jdbcTemplate.query(
                """
                SELECT notice.event_id, account.email
                FROM coach_verification_notice notice
                JOIN users account ON account.id = notice.user_id
                WHERE notice.sent_at IS NULL
                ORDER BY notice.created_at, notice.event_id
                LIMIT 1
                FOR UPDATE OF notice SKIP LOCKED
                """,
                (rs, row) -> new CoachVerificationNotice(
                        rs.getObject("event_id", UUID.class), rs.getString("email"))
        ).stream().findFirst();
    }

    public void markSent(UUID eventId) {
        int updated = jdbcTemplate.update(
                """
                UPDATE coach_verification_notice
                SET sent_at = CURRENT_TIMESTAMP
                WHERE event_id = ? AND sent_at IS NULL
                """, eventId
        );
        if (updated != 1) {
            throw new IllegalStateException("Failed to mark notification as sent");
        }
    }
}
