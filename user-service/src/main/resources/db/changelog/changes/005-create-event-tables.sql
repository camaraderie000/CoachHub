--liquibase formatted sql

--changeset coachhub:user-005-create-event-tables

CREATE TABLE outbox_event
(
    event_id          UUID          NOT NULL,
    topic             VARCHAR(150)  NOT NULL,
    event_key         VARCHAR(150)  NOT NULL,
    payload           JSONB         NOT NULL,

    created_at        TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at      TIMESTAMPTZ,

    attempts          INTEGER       NOT NULL DEFAULT 0,
    next_attempt_at   TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    lock_token        UUID,
    locked_until      TIMESTAMPTZ,

    CONSTRAINT pk_outbox_event
        PRIMARY KEY (event_id),

    CONSTRAINT chk_outbox_event_attempts
        CHECK (attempts >= 0),

    CONSTRAINT chk_outbox_event_payload
        CHECK (jsonb_typeof(payload) = 'object'),

    CONSTRAINT chk_outbox_event_lock
        CHECK (
            (lock_token IS NULL AND locked_until IS NULL)
                OR
            (lock_token IS NOT NULL AND locked_until IS NOT NULL)
            )
);

CREATE INDEX idx_outbox_event_pending
    ON outbox_event (next_attempt_at, created_at)
    WHERE published_at IS NULL;

CREATE TABLE processed_event
(
    consumer_name   VARCHAR(150) NOT NULL,
    event_id        UUID         NOT NULL,
    processed_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_processed_event
        PRIMARY KEY (consumer_name, event_id)
);

CREATE INDEX idx_processed_event_processed_at
    ON processed_event (processed_at);

CREATE TABLE coach_verification_notice
(
    event_id      UUID         NOT NULL,
    coach_id      UUID         NOT NULL,
    user_id       UUID         NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at       TIMESTAMPTZ,

    CONSTRAINT pk_coach_verification_notice
        PRIMARY KEY (event_id)
);

CREATE INDEX idx_coach_verification_notice_pending
    ON coach_verification_notice (created_at)
    WHERE sent_at IS NULL;

--rollback DROP TABLE coach_verification_notice;
--rollback DROP TABLE processed_event;
--rollback DROP TABLE outbox_event;