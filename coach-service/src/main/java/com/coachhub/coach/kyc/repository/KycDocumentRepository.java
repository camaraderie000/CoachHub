package com.coachhub.coach.kyc.repository;

import com.coachhub.coach.kyc.entity.KycDocument;
import com.coachhub.coach.kyc.entity.KycDocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface KycDocumentRepository
        extends JpaRepository<KycDocument, UUID> {

    List<KycDocument> findAllByApplicationIdOrderByCreatedAtAsc(
            UUID applicationId
    );

    boolean existsByApplicationIdAndDocumentType(
            UUID applicationId,
            KycDocumentType documentType
    );
}