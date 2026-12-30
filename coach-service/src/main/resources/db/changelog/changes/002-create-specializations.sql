--liquibase formatted sql

--changeset coachhub:002-create-specializations

CREATE TABLE specializations
(
    code VARCHAR(50)  NOT NULL,
    name VARCHAR(100) NOT NULL,

    CONSTRAINT pk_specializations
        PRIMARY KEY (code),

    CONSTRAINT uk_specializations_name
        UNIQUE (name)
);

INSERT INTO specializations (code, name)
VALUES
    ('FITNESS', 'Фитнес'),
    ('RUNNING', 'Бег'),
    ('POWERLIFTING', 'Пауэрлифтинг'),
    ('BODYBUILDING', 'Бодибилдинг'),
    ('YOGA', 'Йога'),
    ('PILATES', 'Пилатес'),
    ('SWIMMING', 'Плавание'),
    ('BOXING', 'Бокс'),
    ('STRETCHING', 'Стретчинг'),
    ('CROSSFIT', 'Кроссфит');

--rollback DROP TABLE specializations;