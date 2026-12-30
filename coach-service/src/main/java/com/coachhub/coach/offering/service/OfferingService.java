package com.coachhub.coach.offering.service;

import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import com.coachhub.coach.offering.dto.CreateOfferingRequest;
import com.coachhub.coach.offering.dto.OfferingResponse;
import com.coachhub.coach.offering.dto.UpdateOfferingRequest;
import com.coachhub.coach.offering.entity.Offering;
import com.coachhub.coach.offering.repository.OfferingRepository;
import com.coachhub.coach.profile.entity.CoachProfile;
import com.coachhub.coach.profile.repository.CoachProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class OfferingService {

    private final OfferingRepository offeringRepository;

    private final CoachProfileRepository coachRepository;

    private final Clock clock;

    public OfferingService(
            OfferingRepository offeringRepository,
            CoachProfileRepository coachRepository,
            Clock clock
    ) {
        this.offeringRepository = offeringRepository;
        this.coachRepository = coachRepository;
        this.clock = clock;
    }

    @Transactional
    public OfferingResponse create(
            UUID userId,
            CreateOfferingRequest request
    ) {
        CoachProfile coach = findCoachForUpdate(userId);

        validateSpecialization(
                coach,
                request.specialization()
        );

        Offering offering = new Offering(
                coach.getId(),
                request.title(),
                request.specialization(),
                request.format(),
                request.durationMinutes(),
                request.priceMinor(),
                clock.instant()
        );

        Offering saved =
                offeringRepository.saveAndFlush(offering);

        return OfferingResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<OfferingResponse> getMyOfferings(
            UUID userId
    ) {
        CoachProfile coach = coachRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.COACH_NOT_FOUND
                        )
                );

        return offeringRepository
                .findAllByCoachIdOrderByCreatedAtDesc(
                        coach.getId()
                )
                .stream()
                .map(OfferingResponse::from)
                .toList();
    }

    @Transactional
    public OfferingResponse update(
            UUID userId,
            UUID offeringId,
            UpdateOfferingRequest request
    ) {
        if (request.isEmpty()) {

            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST
            );
        }

        CoachProfile coach = findCoachForUpdate(userId);

        Offering offering = offeringRepository
                .findByIdAndCoachId(
                        offeringId,
                        coach.getId()
                )
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.OFFERING_NOT_FOUND
                        )
                );

        if (request.specialization() != null) {

            validateSpecialization(
                    coach,
                    request.specialization()
            );
        }

        offering.update(
                request.title(),
                request.specialization(),
                request.format(),
                request.durationMinutes(),
                request.priceMinor(),
                request.active(),
                clock.instant()
        );

        return OfferingResponse.from(offering);
    }

    private CoachProfile findCoachForUpdate(UUID userId) {

        return coachRepository
                .findByUserIdForUpdate(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.COACH_NOT_FOUND
                        )
                );
    }

    private void validateSpecialization(
            CoachProfile coach,
            String specialization
    ) {
        if (!coach.hasSpecialization(specialization)) {

            throw new BusinessException(
                    ErrorCode.INVALID_SPECIALIZATION
            );
        }
    }
}