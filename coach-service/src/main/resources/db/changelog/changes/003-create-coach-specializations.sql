--liquibase formatted sql

--changeset coachhub:003-create-coach-specializations

CREATE TABLE coach_specializations
(
    coach_id            UUID        NOT NULL,
    specialization_code VARCHAR(50) NOT NULL,

    CONSTRAINT pk_coach_specializations
        PRIMARY KEY (coach_id, specialization_code),

    CONSTRAINT fk_coach_specializations_coach
        FOREIGN KEY (coach_id)
            REFERENCES coach_profiles (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_coach_specializations_specialization
        FOREIGN KEY (specialization_code)
            REFERENCES specializations (code)
);

CREATE INDEX idx_coach_specializations_code
    ON coach_specializations (specialization_code);

--rollback DROP TABLE coach_specializations;