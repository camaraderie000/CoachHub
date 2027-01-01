--liquibase formatted sql

--changeset coachhub:user-006-account-moderation
ALTER TABLE users ADD COLUMN moderation_revision BIGINT NOT NULL DEFAULT 0
    CHECK (moderation_revision >= 0);

CREATE TABLE account_moderation_log (
    event_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    admin_id UUID NOT NULL REFERENCES users(id),
    revision BIGINT NOT NULL CHECK (revision > 0),
    blocked BOOLEAN NOT NULL,
    reason VARCHAR(500) NOT NULL CHECK (char_length(trim(reason)) > 0),
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, revision),
    CHECK (user_id <> admin_id)
);

--rollback DROP TABLE account_moderation_log;
--rollback ALTER TABLE users DROP COLUMN moderation_revision;
