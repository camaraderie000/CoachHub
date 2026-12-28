--liquibase formatted sql

--changeset coachhub:004-create-athlete-profiles-table

CREATE TABLE athlete_profiles
(
    user_id    UUID          NOT NULL,
    city       VARCHAR(100),
    goals      VARCHAR(1000),
    created_at TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_athlete_profiles
        PRIMARY KEY (user_id),

    CONSTRAINT fk_athlete_profiles_user
        FOREIGN KEY (user_id)
            REFERENCES users (id)
            ON DELETE CASCADE,

    CONSTRAINT chk_athlete_profiles_city
        CHECK (
            city IS NULL
                OR char_length(trim(city)) BETWEEN 2 AND 100
            ),

    CONSTRAINT chk_athlete_profiles_goals
        CHECK (
            goals IS NULL
                OR char_length(trim(goals)) BETWEEN 1 AND 1000
            )
);

--rollback DROP TABLE athlete_profiles;