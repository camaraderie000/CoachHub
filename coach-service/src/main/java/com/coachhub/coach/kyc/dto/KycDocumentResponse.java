package com.coachhub.coach.kyc.dto;

import com.coachhub.coach.kyc.entity.KycDocument;
import com.coachhub.coach.kyc.entity.KycDocumentType;

import java.time.Instant;
import java.util.UUID;

public record KycDocumentResponse(

        UUID id,

        KycDocumentType documentType,

        String originalFilename,

        String contentType,

        long fileSize,

        Instant createdAt

) {

    public static KycDocumentResponse from(
            KycDocument document
    ) {
        return new KycDocumentResponse(
                document.getId(),
                document.getDocumentType(),
                document.getOriginalFilename(),
                document.getContentType(),
                document.getFileSize(),
                document.getCreatedAt()
        );
    }
}