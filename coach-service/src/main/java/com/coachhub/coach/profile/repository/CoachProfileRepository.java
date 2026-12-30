package com.coachhub.coach.profile.repository;

import com.coachhub.coach.profile.entity.CoachProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CoachProfileRepository
        extends JpaRepository<CoachProfile, UUID> {

    boolean existsByUserId(UUID userId);

    Optional<CoachProfile> findByUserId(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c
            FROM CoachProfile c
            WHERE c.userId = :userId
            """)
    Optional<CoachProfile> findByUserIdForUpdate(
            @Param("userId") UUID userId
    );
}