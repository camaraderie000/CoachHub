package com.coachhub.user.event;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class CoachVerificationNoticeRepository {

    private final JdbcTemplate jdbcTemplate;

    public CoachVerificationNoticeRepository(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void create(
            UUID eventId,
            UUID coachId,
            UUID userId
    ) {

        jdbcTemplate.update(
                """
                INSERT INTO coach_verification_notice (
                    event_id,
                    coach_id,
                    user_id
                )
                VALUES (?, ?, ?)
                """,
                eventId,
                coachId,
                userId
        );
    }
}