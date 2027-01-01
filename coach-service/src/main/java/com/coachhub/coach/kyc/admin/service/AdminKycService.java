package com.coachhub.coach.kyc.admin.service;

import com.coachhub.coach.client.UserServiceClient;
import com.coachhub.coach.event.CoachEventPublisher;
import com.coachhub.coach.kyc.admin.dto.AdminKycResponse;
import com.coachhub.coach.kyc.admin.dto.KycDecision;
import com.coachhub.coach.kyc.admin.dto.KycDecisionRequest;
import com.coachhub.coach.kyc.admin.dto.KycQueueItemResponse;
import com.coachhub.coach.kyc.admin.dto.KycQueueResponse;
import com.coachhub.coach.kyc.admin.repository.KycReviewRepository;
import com.coachhub.coach.kyc.entity.KycApplication;
import com.coachhub.coach.kyc.entity.KycStatus;
import com.coachhub.coach.kyc.exception.KycErrorCode;
import com.coachhub.coach.kyc.exception.KycException;
import com.coachhub.coach.kyc.repository.KycApplicationRepository;
import com.coachhub.coach.kyc.repository.KycDocumentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class AdminKycService {

    private final KycApplicationRepository applicationRepository;
    private final KycDocumentRepository documentRepository;
    private final KycReviewRepository reviewRepository;
    private final UserServiceClient userServiceClient;
    private final CoachEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public AdminKycService(
            KycApplicationRepository applicationRepository,
            KycDocumentRepository documentRepository,
            KycReviewRepository reviewRepository,
            UserServiceClient userServiceClient,
            CoachEventPublisher eventPublisher,
            TransactionTemplate transactionTemplate,
            Clock clock
    ) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.reviewRepository = reviewRepository;
        this.userServiceClient = userServiceClient;
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public KycQueueResponse getQueue(UUID administratorId, KycStatus status, int page, int size) {
        userServiceClient.requireActiveUser(administratorId);
        if (page < 0 || size < 1 || size > 100) {
            throw new KycException(KycErrorCode.KYC_INVALID_REQUEST);
        }

        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.asc("submittedAt"), Sort.Order.asc("id")));

        Page<KycApplication> applications = switch (status) {
            case PENDING -> applicationRepository.findByStatus(status, pageable);
            case UNDER_REVIEW -> applicationRepository.findByStatusAndReviewerId(
                    status, administratorId, pageable);
            default -> throw new KycException(KycErrorCode.KYC_INVALID_QUEUE_STATUS);
        };

        return new KycQueueResponse(
                applications.getContent().stream().map(KycQueueItemResponse::from).toList(),
                applications.getNumber(), applications.getSize(),
                applications.getTotalElements(), applications.getTotalPages()
        );
    }

    public AdminKycResponse getApplication(UUID administratorId, UUID applicationId) {
        userServiceClient.requireActiveUser(administratorId);
        return transactionTemplate.execute(transaction -> {
            KycApplication application = applicationRepository.findById(applicationId)
                    .orElseThrow(this::applicationNotFound);
            requireNotOwner(administratorId, application.getCoachId());
            if (!application.isUnderReview() || !application.isAssignedTo(administratorId)) {
                throw new KycException(KycErrorCode.KYC_REVIEWER_ACCESS_DENIED);
            }
            return buildResponse(application);
        });
    }

    public AdminKycResponse claim(UUID administratorId, UUID applicationId) {
        userServiceClient.requireActiveUser(administratorId);
        return transactionTemplate.execute(transaction -> {
            KycApplication application = applicationRepository.findByIdForUpdate(applicationId)
                    .orElseThrow(this::applicationNotFound);
            requireNotOwner(administratorId, application.getCoachId());
            application.claim(administratorId, clock.instant());
            applicationRepository.flush();
            return buildResponse(application);
        });
    }

    public AdminKycResponse decide(
            UUID administratorId, UUID applicationId, KycDecisionRequest request, String requestId
    ) {
        userServiceClient.requireActiveUser(administratorId);
        validateDecision(request);

        return transactionTemplate.execute(transaction -> {
            KycApplication application = applicationRepository.findByIdForUpdate(applicationId)
                    .orElseThrow(this::applicationNotFound);
            UUID coachUserId = requireNotOwner(administratorId, application.getCoachId());

            if (request.decision() == KycDecision.APPROVED) {
                application.approve(administratorId, clock.instant());
                applicationRepository.flush();
                eventPublisher.coachVerified(application.getCoachId(), coachUserId, requestId);
            } else {
                application.reject(administratorId, request.rejectionReason(), clock.instant());
                applicationRepository.flush();
            }
            return AdminKycResponse.from(application, List.of());
        });
    }

    private void validateDecision(KycDecisionRequest request) {
        if (request == null || request.decision() == null) {
            throw new KycException(KycErrorCode.KYC_INVALID_DECISION);
        }
        boolean hasReason = request.rejectionReason() != null && !request.rejectionReason().isBlank();
        if (request.decision() == KycDecision.APPROVED && hasReason) {
            throw new KycException(KycErrorCode.KYC_INVALID_DECISION);
        }
        if (request.decision() == KycDecision.REJECTED && !hasReason) {
            throw new KycException(KycErrorCode.KYC_INVALID_REJECTION_REASON);
        }
    }

    private UUID requireNotOwner(UUID administratorId, UUID coachId) {
        UUID coachUserId = reviewRepository.findCoachUserId(coachId)
                .orElseThrow(this::applicationNotFound);
        if (coachUserId.equals(administratorId)) {
            throw new KycException(KycErrorCode.KYC_SELF_REVIEW_FORBIDDEN);
        }
        return coachUserId;
    }

    private AdminKycResponse buildResponse(KycApplication application) {
        return AdminKycResponse.from(application,
                documentRepository.findAllByApplicationIdOrderByCreatedAtAsc(application.getId()));
    }

    private KycException applicationNotFound() {
        return new KycException(KycErrorCode.KYC_APPLICATION_NOT_FOUND);
    }
}
