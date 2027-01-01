package com.coachhub.coach.event;

import com.coachhub.contracts.event.EventEnvelope;
import com.coachhub.contracts.event.UserStatusChangedEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AccountStatusProjection {

    private final JdbcTemplate jdbc;

    public AccountStatusProjection(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void apply(EventEnvelope<UserStatusChangedEvent> event) {
        int inserted = jdbc.update("""
                INSERT INTO processed_event (consumer_name, event_id)
                VALUES ('coach-service.account-status', ?)
                ON CONFLICT (consumer_name, event_id) DO NOTHING
                """, event.eventId());
        if (inserted == 0) {
            return;
        }

        // The two topics can arrive out of order. Never roll back a newer decision.
        UserStatusChangedEvent data = event.data();
        jdbc.update("""
                INSERT INTO coach_account_status (user_id, blocked, revision, event_id)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (user_id) DO UPDATE
                SET blocked = EXCLUDED.blocked, revision = EXCLUDED.revision,
                    event_id = EXCLUDED.event_id, updated_at = CURRENT_TIMESTAMP
                WHERE coach_account_status.revision < EXCLUDED.revision
                """, data.userId(), data.blocked(), data.revision(), event.eventId());
    }

    public boolean isBlocked(UUID userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM coach_account_status WHERE user_id = ? AND blocked)
                """, Boolean.class, userId));
    }
}
