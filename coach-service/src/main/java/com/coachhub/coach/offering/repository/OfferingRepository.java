package com.coachhub.coach.offering.repository;

import com.coachhub.coach.offering.entity.Offering;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface OfferingRepository
        extends JpaRepository<Offering, UUID> {

    List<Offering> findAllByCoachIdOrderByCreatedAtDesc(
            UUID coachId
    );

    Optional<Offering> findByIdAndCoachId(
            UUID id,
            UUID coachId
    );

    @Query("""
            SELECT DISTINCT o.specializationCode
            FROM Offering o
            WHERE o.coachId = :coachId
            """)
    Set<String> findUsedSpecializations(
            @Param("coachId") UUID coachId
    );
}