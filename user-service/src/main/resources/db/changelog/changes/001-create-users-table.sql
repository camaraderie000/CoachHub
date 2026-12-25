--liquibase formatted sql

--changeset coachhub:001-create-users-table

CREATE TABLE users
(
    id               UUID         NOT NULL,
    email            VARCHAR(254) NOT NULL,
    email_normalized VARCHAR(254) NOT NULL,
    password_hash    VARCHAR(255) NOT NULL,
    display_name     VARCHAR(100) NOT NULL,
    status           VARCHAR(30)  NOT NULL DEFAULT 'PENDING_EMAIL',
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_users
        PRIMARY KEY (id),

    CONSTRAINT uk_users_email_normalized
        UNIQUE (email_normalized),

    CONSTRAINT chk_users_status
        CHECK (status IN ('PENDING_EMAIL', 'ACTIVE', 'BLOCKED')),

    CONSTRAINT chk_users_display_name
        CHECK (char_length(trim(display_name)) BETWEEN 2 AND 100),

    CONSTRAINT chk_users_email_normalized
        CHECK (email_normalized = lower(trim(email_normalized)))
);