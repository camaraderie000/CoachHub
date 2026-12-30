--liquibase formatted sql

--changeset coachhub:004-create-offerings

CREATE TABLE offerings
(
    id                  UUID         NOT NULL,
    coach_id            UUID         NOT NULL,
    title               VARCHAR(150) NOT NULL,
    specialization_code VARCHAR(50)  NOT NULL,
    format              VARCHAR(20)  NOT NULL,
    duration_minutes    INTEGER      NOT NULL,
    price_minor         BIGINT       NOT NULL,
    currency            VARCHAR(3)   NOT NULL DEFAULT 'RUB',
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_offerings
        PRIMARY KEY (id),

    CONSTRAINT fk_offerings_coach
        FOREIGN KEY (coach_id)
            REFERENCES coach_profiles (id),

    CONSTRAINT fk_offerings_specialization
        FOREIGN KEY (specialization_code)
            REFERENCES specializations (code),

    CONSTRAINT chk_offerings_title
        CHECK (char_length(trim(title)) BETWEEN 2 AND 150),

    CONSTRAINT chk_offerings_format
        CHECK (format IN ('ONLINE', 'OFFLINE')),

    CONSTRAINT chk_offerings_duration
        CHECK (duration_minutes BETWEEN 15 AND 480),

    CONSTRAINT chk_offerings_price
        CHECK (price_minor > 0),

    CONSTRAINT chk_offerings_currency
        CHECK (currency = 'RUB')
);

CREATE INDEX idx_offerings_coach_id
    ON offerings (coach_id);

CREATE INDEX idx_offerings_specialization
    ON offerings (specialization_code);

CREATE INDEX idx_offerings_active_price
    ON offerings (price_minor)
    WHERE active = TRUE;

--rollback DROP TABLE offerings;