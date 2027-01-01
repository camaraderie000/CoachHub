package com.coachhub.coach.kyc.admin.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class KycReviewRepository {

    private final JdbcTemplate jdbcTemplate;

    public KycReviewRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UUID> findCoachUserId(UUID coachId) {
        return jdbcTemplate.query(
                "SELECT user_id FROM coach_profiles WHERE id = ?",
                (rs, row) -> rs.getObject("user_id", UUID.class),
                coachId
        ).stream().findFirst();
    }

    public boolean canReviewDocument(UUID documentId, UUID administratorId) {
        Boolean allowed = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM kyc_documents d
                    JOIN kyc_applications a ON a.id = d.application_id
                    JOIN coach_profiles c ON c.id = a.coach_id
                    WHERE d.id = ?
                      AND a.reviewer_id = ?
                      AND a.status = 'UNDER_REVIEW'
                      AND c.user_id <> ?
                )
                """,
                Boolean.class, documentId, administratorId, administratorId
        );
        return Boolean.TRUE.equals(allowed);
    }
}
