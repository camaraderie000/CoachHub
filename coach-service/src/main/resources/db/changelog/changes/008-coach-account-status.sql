--liquibase formatted sql

--changeset coachhub:coach-008-account-status
CREATE TABLE coach_account_status (
    user_id UUID PRIMARY KEY,
    blocked BOOLEAN NOT NULL,
    revision BIGINT NOT NULL CHECK (revision > 0),
    event_id UUID NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Events can arrive before a user creates a coach profile.
CREATE VIEW unblocked_coach_profiles AS
SELECT c.*
FROM coach_profiles c
WHERE NOT EXISTS (
    SELECT 1 FROM coach_account_status s
    WHERE s.user_id = c.user_id AND s.blocked
);

--rollback DROP VIEW unblocked_coach_profiles;
--rollback DROP TABLE coach_account_status;
