package com.coachhub.coach.kyc.entity;

import com.coachhub.coach.storage.StoredFile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "kyc_documents")
public class KycDocument {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(
            name = "application_id",
            nullable = false,
            updatable = false
    )
    private UUID applicationId;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "document_type",
            nullable = false,
            length = 30,
            updatable = false
    )
    private KycDocumentType documentType;

    @Column(
            name = "file_key",
            nullable = false,
            updatable = false
    )
    private UUID fileKey;

    @Column(
            name = "original_filename",
            nullable = false,
            length = 255,
            updatable = false
    )
    private String originalFilename;

    @Column(
            name = "content_type",
            nullable = false,
            length = 100,
            updatable = false
    )
    private String contentType;

    @Column(
            name = "file_size",
            nullable = false,
            updatable = false
    )
    private long fileSize;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    protected KycDocument() {
    }

    public static KycDocument create(
            UUID applicationId,
            KycDocumentType documentType,
            StoredFile storedFile,
            Instant now
    ) {
        KycDocument document = new KycDocument();

        document.id = UUID.randomUUID();
        document.applicationId = applicationId;
        document.documentType = documentType;

        document.fileKey = storedFile.fileKey();
        document.originalFilename = storedFile.originalFilename();
        document.contentType = storedFile.contentType();
        document.fileSize = storedFile.fileSize();

        document.createdAt = now;

        return document;
    }

    public UUID getId() {
        return id;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public KycDocumentType getDocumentType() {
        return documentType;
    }

    public UUID getFileKey() {
        return fileKey;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getContentType() {
        return contentType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}