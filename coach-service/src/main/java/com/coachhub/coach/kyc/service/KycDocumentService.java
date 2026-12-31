package com.coachhub.coach.kyc.service;

import com.coachhub.coach.client.UserServiceClient;
import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import com.coachhub.coach.kyc.dto.DownloadedDocument;
import com.coachhub.coach.kyc.dto.KycDocumentResponse;
import com.coachhub.coach.kyc.entity.KycApplication;
import com.coachhub.coach.kyc.entity.KycDocument;
import com.coachhub.coach.kyc.entity.KycDocumentType;
import com.coachhub.coach.kyc.exception.KycErrorCode;
import com.coachhub.coach.kyc.exception.KycException;
import com.coachhub.coach.kyc.repository.KycApplicationRepository;
import com.coachhub.coach.kyc.repository.KycDocumentRepository;
import com.coachhub.coach.profile.repository.CoachProfileRepository;
import com.coachhub.coach.storage.FileStorage;
import com.coachhub.coach.storage.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class KycDocumentService {

    private static final Logger log =
            LoggerFactory.getLogger(KycDocumentService.class);

    private final KycDocumentRepository documentRepository;

    private final KycApplicationRepository applicationRepository;

    private final CoachProfileRepository coachProfileRepository;

    private final UserServiceClient userServiceClient;

    private final FileStorage fileStorage;

    private final TransactionTemplate transactionTemplate;

    private final Clock clock;

    public KycDocumentService(
            KycDocumentRepository documentRepository,
            KycApplicationRepository applicationRepository,
            CoachProfileRepository coachProfileRepository,
            UserServiceClient userServiceClient,
            FileStorage fileStorage,
            TransactionTemplate transactionTemplate,
            Clock clock
    ) {
        this.documentRepository = documentRepository;
        this.applicationRepository = applicationRepository;
        this.coachProfileRepository = coachProfileRepository;
        this.userServiceClient = userServiceClient;
        this.fileStorage = fileStorage;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public KycDocumentResponse upload(
            UUID userId,
            UUID applicationId,
            KycDocumentType documentType,
            MultipartFile file
    ) {

        userServiceClient.requireActiveUser(userId);

        UUID coachId = findCoachId(userId);

        KycApplication application = applicationRepository
                .findByIdAndCoachId(applicationId, coachId)
                .orElseThrow(this::applicationNotFound);

        requireDraft(application);

        validateDocumentType(documentType, file);

        StoredFile storedFile = fileStorage.upload(file);

        UploadCleanup cleanup = new UploadCleanup(
                storedFile.fileKey()
        );

        try {

            return transactionTemplate.execute(transaction -> {

                TransactionSynchronizationManager
                        .registerSynchronization(cleanup);

                cleanup.registered = true;

                KycApplication lockedApplication =
                        applicationRepository
                                .findOwnedForUpdate(
                                        applicationId,
                                        coachId
                                )
                                .orElseThrow(
                                        this::applicationNotFound
                                );

                requireDraft(lockedApplication);

                Instant now = clock.instant();

                KycDocument document = KycDocument.create(
                        applicationId,
                        documentType,
                        storedFile,
                        now
                );

                lockedApplication.documentAdded(now);

                KycDocument saved = documentRepository
                        .saveAndFlush(document);

                return KycDocumentResponse.from(saved);
            });

        } catch (RuntimeException exception) {

            if (!cleanup.registered) {
                deleteQuietly(storedFile.fileKey());
            }

            throw exception;
        }
    }

    public DownloadedDocument download(
            UUID userId,
            UUID documentId
    ) {

        userServiceClient.requireActiveUser(userId);

        UUID coachId = findCoachId(userId);

        KycDocument document = documentRepository
                .findById(documentId)
                .orElseThrow(this::documentNotFound);

        applicationRepository
                .findByIdAndCoachId(
                        document.getApplicationId(),
                        coachId
                )
                .orElseThrow(this::documentNotFound);

        byte[] content = fileStorage.download(
                document.getFileKey()
        );

        return new DownloadedDocument(
                document.getOriginalFilename(),
                document.getContentType(),
                content
        );
    }

    private UUID findCoachId(UUID userId) {

        return coachProfileRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.COACH_NOT_FOUND
                        )
                )
                .getId();
    }

    private void requireDraft(KycApplication application) {

        if (!application.isDraft()) {
            throw new KycException(
                    KycErrorCode.KYC_APPLICATION_NOT_DRAFT
            );
        }
    }

    private void validateDocumentType(
            KycDocumentType documentType,
            MultipartFile file
    ) {

        if (documentType == null) {
            throw new KycException(
                    KycErrorCode.KYC_INVALID_REQUEST
            );
        }

        if (file == null || file.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.FILE_EMPTY
            );
        }

        if (documentType != KycDocumentType.PHOTO) {
            return;
        }

        String contentType = file.getContentType();

        boolean isImage =
                "image/jpeg".equalsIgnoreCase(contentType)
                        || "image/png".equalsIgnoreCase(contentType);

        if (!isImage) {
            throw new KycException(
                    KycErrorCode.KYC_INVALID_PHOTO_TYPE
            );
        }
    }

    private void deleteQuietly(UUID fileKey) {

        try {
            fileStorage.delete(fileKey);

        } catch (RuntimeException exception) {

            log.error(
                    "Failed to clean up an uploaded KYC document"
            );
        }
    }

    private KycException applicationNotFound() {
        return new KycException(
                KycErrorCode.KYC_APPLICATION_NOT_FOUND
        );
    }

    private KycException documentNotFound() {
        return new KycException(
                KycErrorCode.KYC_DOCUMENT_NOT_FOUND
        );
    }

    private final class UploadCleanup
            implements TransactionSynchronization {

        private final UUID fileKey;

        private boolean registered;

        private UploadCleanup(UUID fileKey) {
            this.fileKey = fileKey;
        }

        @Override
        public void afterCompletion(int status) {

            if (status == STATUS_ROLLED_BACK) {
                deleteQuietly(fileKey);
            }

            if (status == STATUS_UNKNOWN) {
                log.error(
                        "Unknown transaction outcome for a KYC upload"
                );
            }
        }
    }
}