package com.coachhub.user.admin;

import com.coachhub.contracts.event.EventEnvelope;
import com.coachhub.contracts.event.UserStatusChangedEvent;
import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.session.RefreshSessionRepository;
import com.coachhub.user.auth.session.RefreshSessionStatus;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class AccountModerationService {

    private final UserRepository users;
    private final RefreshSessionRepository sessions;
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;

    public AccountModerationService(
            UserRepository users,
            RefreshSessionRepository sessions,
            JdbcTemplate jdbc,
            ObjectMapper mapper,
            Clock clock
    ) {
        this.users = users;
        this.sessions = sessions;
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public AccountModerationResult change(
            UUID adminId, UUID userId, boolean blocked, String reason, String requestId
    ) {
        User admin = users.findById(adminId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCESS_DENIED));
        if (admin.getStatus() != UserStatus.ACTIVE || !admin.hasRole(UserRole.ADMIN)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        if (adminId.equals(userId)) {
            throw new BusinessException(ErrorCode.ACCOUNT_MODERATION_FORBIDDEN);
        }

        // Login, refresh and moderation serialize changes on the same account row.
        User target = users.findByIdForUpdate(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        if (target.hasRole(UserRole.ADMIN)) {
            throw new BusinessException(ErrorCode.ACCOUNT_MODERATION_FORBIDDEN);
        }
        UserStatus expected = blocked ? UserStatus.ACTIVE : UserStatus.BLOCKED;
        if (target.getStatus() != expected) {
            throw new BusinessException(ErrorCode.ACCOUNT_STATUS_CONFLICT);
        }

        Instant now = clock.instant();
        target.changeBlockStatus(blocked, now);
        users.flush();
        int revoked = blocked ? sessions.revokeAllByUserId(
                userId, RefreshSessionStatus.ACTIVE, RefreshSessionStatus.REVOKED) : 0;

        var data = new UserStatusChangedEvent(userId, blocked, target.getModerationRevision());
        var event = EventEnvelope.create(data.topic(), now, requestId, data);

        jdbc.update("""
                INSERT INTO account_moderation_log
                    (event_id, user_id, admin_id, revision, blocked, reason, changed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, event.eventId(), userId, adminId, data.revision(), blocked, reason, Timestamp.from(now));

        try {
            jdbc.update("""
                    INSERT INTO outbox_event (event_id, topic, event_key, payload)
                    VALUES (?, ?, ?, CAST(? AS JSONB))
                    """, event.eventId(), data.topic(), userId.toString(), mapper.writeValueAsString(event));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Could not serialize account event", failure);
        }

        return new AccountModerationResult(
                userId, target.getStatus(), data.revision(), revoked, event.eventId());
    }
}
