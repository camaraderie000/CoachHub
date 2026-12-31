package com.coachhub.coach.kyc.service;

import com.coachhub.coach.client.UserServiceClient;
import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import com.coachhub.coach.kyc.dto.KycApplicationResponse;
import com.coachhub.coach.kyc.entity.KycApplication;
import com.coachhub.coach.kyc.entity.KycDocument;
import com.coachhub.coach.kyc.entity.KycDocumentType;
import com.coachhub.coach.kyc.entity.KycStatus;
import com.coachhub.coach.kyc.exception.KycErrorCode;
import com.coachhub.coach.kyc.exception.KycException;
import com.coachhub.coach.kyc.repository.KycApplicationRepository;
import com.coachhub.coach.kyc.repository.KycDocumentRepository;
import com.coachhub.coach.profile.repository.CoachProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class KycApplicationService {

    private static final Set<KycStatus> BLOCKING_STATUSES =
            EnumSet.of(
                    KycStatus.DRAFT,
                    KycStatus.PENDING,
                    KycStatus.UNDER_REVIEW,
                    KycStatus.APPROVED
            );

    private final KycApplicationRepository applicationRepository;

    private final KycDocumentRepository documentRepository;

    private final CoachProfileRepository coachProfileRepository;

    private final UserServiceClient userServiceClient;

    private final TransactionTemplate transactionTemplate;

    private final Clock clock;

    public KycApplicationService(
            KycApplicationRepository applicationRepository,
            KycDocumentRepository documentRepository,
            CoachProfileRepository coachProfileRepository,
            UserServiceClient userServiceClient,
            TransactionTemplate transactionTemplate,
            Clock clock
    ) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.coachProfileRepository = coachProfileRepository;
        this.userServiceClient = userServiceClient;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public KycApplicationResponse create(UUID userId) {

        userServiceClient.requireActiveUser(userId);

        return transactionTemplate.execute(transaction -> {

            UUID coachId = coachProfileRepository
                    .findByUserIdForUpdate(userId)
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.COACH_NOT_FOUND
                            )
                    )
                    .getId();

            boolean alreadyExists = applicationRepository
                    .existsByCoachIdAndStatusIn(
                            coachId,
                            BLOCKING_STATUSES
                    );

            if (alreadyExists) {
                throw new KycException(
                        KycErrorCode.KYC_APPLICATION_ALREADY_EXISTS
                );
            }

            KycApplication application = KycApplication.create(
                    coachId,
                    clock.instant()
            );

            KycApplication saved = applicationRepository
                    .saveAndFlush(application);

            return KycApplicationResponse.from(
                    saved,
                    List.of()
            );
        });
    }

    public KycApplicationResponse getCurrent(UUID userId) {

        userServiceClient.requireActiveUser(userId);

        return transactionTemplate.execute(transaction -> {

            UUID coachId = coachProfileRepository
                    .findByUserId(userId)
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.COACH_NOT_FOUND
                            )
                    )
                    .getId();

            return applicationRepository
                    .findFirstByCoachIdOrderByCreatedAtDescIdDesc(
                            coachId
                    )
                    .map(this::buildResponse)
                    .orElseGet(
                            KycApplicationResponse::notSubmitted
                    );
        });
    }

    public KycApplicationResponse submit(
            UUID userId,
            UUID applicationId
    ) {

        userServiceClient.requireActiveUser(userId);

        return transactionTemplate.execute(transaction -> {

            UUID coachId = coachProfileRepository
                    .findByUserId(userId)
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.COACH_NOT_FOUND
                            )
                    )
                    .getId();

            KycApplication application = applicationRepository
                    .findOwnedForUpdate(
                            applicationId,
                            coachId
                    )
                    .orElseThrow(() ->
                            new KycException(
                                    KycErrorCode.KYC_APPLICATION_NOT_FOUND
                            )
                    );

            if (!application.isDraft()) {
                throw new KycException(
                        KycErrorCode.KYC_APPLICATION_NOT_DRAFT
                );
            }

            List<KycDocument> documents = documentRepository
                    .findAllByApplicationIdOrderByCreatedAtAsc(
                            applicationId
                    );

            validateRequiredDocuments(documents);

            application.submit(clock.instant());

            applicationRepository.flush();

            return KycApplicationResponse.from(
                    application,
                    documents
            );
        });
    }

    private void validateRequiredDocuments(
            List<KycDocument> documents
    ) {

        boolean hasIdentityDocument = documents.stream()
                .anyMatch(document ->
                        document.getDocumentType()
                                == KycDocumentType.IDENTITY_DOCUMENT
                );

        boolean hasPhoto = documents.stream()
                .anyMatch(document ->
                        document.getDocumentType()
                                == KycDocumentType.PHOTO
                );

        if (!hasIdentityDocument || !hasPhoto) {
            throw new KycException(
                    KycErrorCode.KYC_REQUIRED_DOCUMENTS_MISSING
            );
        }
    }

    private KycApplicationResponse buildResponse(
            KycApplication application
    ) {

        List<KycDocument> documents = documentRepository
                .findAllByApplicationIdOrderByCreatedAtAsc(
                        application.getId()
                );

        return KycApplicationResponse.from(
                application,
                documents
        );
    }
}