package com.coachhub.user.account.repository;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    boolean existsByEmailNormalized(String emailNormalized);

    Optional<User> findByEmailNormalized(String emailNormalized);

    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("""
            UPDATE User u
            SET u.status = :newStatus,
                u.updatedAt = :updatedAt
            WHERE u.id = :userId
              AND u.status = :expectedStatus
            """)
    int updateStatusIfCurrent(
            @Param("userId") UUID userId,
            @Param("expectedStatus") UserStatus expectedStatus,
            @Param("newStatus") UserStatus newStatus,
            @Param("updatedAt") Instant updatedAt
    );
}