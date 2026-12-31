--liquibase formatted sql

--changeset coachhub:005-create-kyc-applications

CREATE TABLE kyc_applications
(
    id                  UUID         NOT NULL,
    coach_id            UUID         NOT NULL,
    status              VARCHAR(30)  NOT NULL DEFAULT 'DRAFT',

    reviewer_id         UUID,
    rejection_reason    VARCHAR(1000),

    created_at          TIMESTAMPTZ  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,
    submitted_at        TIMESTAMPTZ,
    claimed_at          TIMESTAMPTZ,
    reviewed_at         TIMESTAMPTZ,

    CONSTRAINT pk_kyc_applications
        PRIMARY KEY (id),

    CONSTRAINT fk_kyc_applications_coach
        FOREIGN KEY (coach_id)
            REFERENCES coach_profiles (id),

    CONSTRAINT chk_kyc_applications_status
        CHECK (
            status IN (
                       'DRAFT',
                       'PENDING',
                       'UNDER_REVIEW',
                       'APPROVED',
                       'REJECTED'
                )
            ),

    CONSTRAINT chk_kyc_applications_rejection_reason
        CHECK (
            (
                status = 'REJECTED'
                    AND rejection_reason IS NOT NULL
                    AND char_length(trim(rejection_reason)) > 0
                )
                OR
            (
                status <> 'REJECTED'
                    AND rejection_reason IS NULL
                )
            ),

    CONSTRAINT chk_kyc_applications_submission
        CHECK (
            (status = 'DRAFT' AND submitted_at IS NULL)
                OR
            (status <> 'DRAFT' AND submitted_at IS NOT NULL)
            ),

    CONSTRAINT chk_kyc_applications_reviewer
        CHECK (
            (
                status IN ('DRAFT', 'PENDING')
                    AND reviewer_id IS NULL
                    AND claimed_at IS NULL
                    AND reviewed_at IS NULL
                )
                OR
            (
                status = 'UNDER_REVIEW'
                    AND reviewer_id IS NOT NULL
                    AND claimed_at IS NOT NULL
                    AND reviewed_at IS NULL
                )
                OR
            (
                status IN ('APPROVED', 'REJECTED')
                    AND reviewer_id IS NOT NULL
                    AND claimed_at IS NOT NULL
                    AND reviewed_at IS NOT NULL
                )
            )
);

CREATE UNIQUE INDEX uk_kyc_applications_current_coach
    ON kyc_applications (coach_id)
    WHERE status IN (
        'DRAFT',
        'PENDING',
        'UNDER_REVIEW',
        'APPROVED'
    );

CREATE INDEX idx_kyc_applications_coach_created
    ON kyc_applications (coach_id, created_at DESC);

CREATE INDEX idx_kyc_applications_status_submitted
    ON kyc_applications (status, submitted_at);

CREATE INDEX idx_kyc_applications_reviewer
    ON kyc_applications (reviewer_id)
    WHERE reviewer_id IS NOT NULL;

--rollback DROP TABLE kyc_applications;