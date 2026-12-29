package com.coachhub.user.auth.session;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RefreshSessionRepository
        extends JpaRepository<RefreshSession, UUID> {

    Optional<RefreshSession> findByTokenHash(String tokenHash);

    @Query("""
            SELECT s.userId
            FROM RefreshSession s
            WHERE s.tokenHash = :tokenHash
            """)
    Optional<UUID> findUserIdByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE RefreshSession s
            SET s.status = :revokedStatus
            WHERE s.familyId = :familyId
              AND s.status = :activeStatus
            """)
    int revokeFamily(
            @Param("familyId") UUID familyId,
            @Param("activeStatus") RefreshSessionStatus activeStatus,
            @Param("revokedStatus") RefreshSessionStatus revokedStatus
    );

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE RefreshSession s
            SET s.status = :revokedStatus
            WHERE s.userId = :userId
              AND s.status = :activeStatus
            """)
    int revokeAllByUserId(
            @Param("userId") UUID userId,
            @Param("activeStatus") RefreshSessionStatus activeStatus,
            @Param("revokedStatus") RefreshSessionStatus revokedStatus
    );
}