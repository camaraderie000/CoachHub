package com.coachhub.coach.kyc.repository;

import com.coachhub.coach.kyc.entity.KycApplication;
import com.coachhub.coach.kyc.entity.KycStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface KycApplicationRepository
        extends JpaRepository<KycApplication, UUID> {

    Optional<KycApplication> findFirstByCoachIdOrderByCreatedAtDescIdDesc(
            UUID coachId
    );

    boolean existsByCoachIdAndStatusIn(
            UUID coachId,
            Collection<KycStatus> statuses
    );

    Optional<KycApplication> findByIdAndCoachId(
            UUID id,
            UUID coachId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT application
            FROM KycApplication application
            WHERE application.id = :applicationId
              AND application.coachId = :coachId
            """)
    Optional<KycApplication> findOwnedForUpdate(
            @Param("applicationId") UUID applicationId,
            @Param("coachId") UUID coachId
    );
}