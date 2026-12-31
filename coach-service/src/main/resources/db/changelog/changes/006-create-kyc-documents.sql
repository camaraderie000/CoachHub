--liquibase formatted sql

--changeset coachhub:006-create-kyc-documents

CREATE TABLE kyc_documents
(
    id                  UUID          NOT NULL,
    application_id      UUID          NOT NULL,
    document_type       VARCHAR(30)   NOT NULL,

    file_key            UUID          NOT NULL,
    original_filename   VARCHAR(255)  NOT NULL,
    content_type        VARCHAR(100)  NOT NULL,
    file_size           BIGINT        NOT NULL,

    created_at          TIMESTAMPTZ   NOT NULL,

    CONSTRAINT pk_kyc_documents
        PRIMARY KEY (id),

    CONSTRAINT fk_kyc_documents_application
        FOREIGN KEY (application_id)
            REFERENCES kyc_applications (id),

    CONSTRAINT uk_kyc_documents_file_key
        UNIQUE (file_key),

    CONSTRAINT chk_kyc_documents_type
        CHECK (
            document_type IN (
                              'IDENTITY_DOCUMENT',
                              'PHOTO',
                              'CERTIFICATE'
                )
            ),

    CONSTRAINT chk_kyc_documents_content_type
        CHECK (
            content_type IN (
                             'application/pdf',
                             'image/jpeg',
                             'image/png'
                )
            ),

    CONSTRAINT chk_kyc_documents_photo_type
        CHECK (
            document_type <> 'PHOTO'
                OR content_type IN ('image/jpeg', 'image/png')
            ),

    CONSTRAINT chk_kyc_documents_file_size
        CHECK (
            file_size > 0
                AND file_size <= 5242880
            ),

    CONSTRAINT chk_kyc_documents_filename
        CHECK (
            char_length(trim(original_filename)) > 0
            )
);

CREATE INDEX idx_kyc_documents_application
    ON kyc_documents (application_id, document_type);

--rollback DROP TABLE kyc_documents;