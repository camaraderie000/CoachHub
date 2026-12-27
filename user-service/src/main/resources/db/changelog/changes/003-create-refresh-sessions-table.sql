--liquibase formatted sql

--changeset coachhub:003-create-refresh-sessions-table

CREATE TABLE refresh_sessions
(
    id          UUID        NOT NULL,
    user_id     UUID        NOT NULL,
    family_id   UUID        NOT NULL,
    token_hash  VARCHAR(64) NOT NULL,
    status      VARCHAR(20) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_refresh_sessions
        PRIMARY KEY (id),

    CONSTRAINT fk_refresh_sessions_user
        FOREIGN KEY (user_id)
            REFERENCES users (id)
            ON DELETE CASCADE,

    CONSTRAINT uk_refresh_sessions_token_hash
        UNIQUE (token_hash),

    CONSTRAINT chk_refresh_sessions_status
        CHECK (status IN ('ACTIVE', 'USED', 'REVOKED')),

    CONSTRAINT chk_refresh_sessions_expiration
        CHECK (expires_at > created_at)
);

CREATE INDEX idx_refresh_sessions_user_id
    ON refresh_sessions (user_id);

CREATE INDEX idx_refresh_sessions_family_id
    ON refresh_sessions (family_id);

CREATE INDEX idx_refresh_sessions_expires_at
    ON refresh_sessions (expires_at);

CREATE UNIQUE INDEX uk_refresh_sessions_active_family
    ON refresh_sessions (family_id)
    WHERE status = 'ACTIVE';