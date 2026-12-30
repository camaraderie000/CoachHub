--liquibase formatted sql

--changeset coachhub:001-create-coach-profiles

CREATE TABLE coach_profiles
(
    id               UUID          NOT NULL,
    user_id          UUID          NOT NULL,
    display_name     VARCHAR(100)  NOT NULL,
    description      VARCHAR(3000) NOT NULL,
    city             VARCHAR(100)  NOT NULL,
    experience_years INTEGER       NOT NULL,
    education        VARCHAR(1000) NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL,
    updated_at       TIMESTAMPTZ   NOT NULL,

    CONSTRAINT pk_coach_profiles
        PRIMARY KEY (id),

    CONSTRAINT uk_coach_profiles_user_id
        UNIQUE (user_id),

    CONSTRAINT chk_coach_profiles_display_name
        CHECK (char_length(trim(display_name)) BETWEEN 2 AND 100),

    CONSTRAINT chk_coach_profiles_description
        CHECK (char_length(trim(description)) BETWEEN 10 AND 3000),

    CONSTRAINT chk_coach_profiles_city
        CHECK (char_length(trim(city)) BETWEEN 2 AND 100),

    CONSTRAINT chk_coach_profiles_experience
        CHECK (experience_years BETWEEN 0 AND 80),

    CONSTRAINT chk_coach_profiles_education
        CHECK (char_length(trim(education)) BETWEEN 2 AND 1000)
);

CREATE INDEX idx_coach_profiles_city
    ON coach_profiles (city);

--rollback DROP TABLE coach_profiles;