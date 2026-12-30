package com.coachhub.coach.profile.service;

import com.coachhub.coach.client.PublicUserResponse;
import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import com.coachhub.coach.offering.repository.OfferingRepository;
import com.coachhub.coach.profile.dto.CoachResponse;
import com.coachhub.coach.profile.dto.CreateCoachRequest;
import com.coachhub.coach.profile.dto.UpdateCoachRequest;
import com.coachhub.coach.profile.entity.CoachProfile;
import com.coachhub.coach.profile.repository.CoachProfileRepository;
import com.coachhub.coach.specialization.repository.SpecializationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Set;
import java.util.UUID;

@Service
public class CoachProfileService {

    private final CoachProfileRepository coachRepository;

    private final SpecializationRepository specializationRepository;

    private final OfferingRepository offeringRepository;

    private final Clock clock;

    public CoachProfileService(
            CoachProfileRepository coachRepository,
            SpecializationRepository specializationRepository,
            OfferingRepository offeringRepository,
            Clock clock
    ) {
        this.coachRepository = coachRepository;
        this.specializationRepository = specializationRepository;
        this.offeringRepository = offeringRepository;
        this.clock = clock;
    }

    @Transactional
    public CoachResponse create(
            PublicUserResponse account,
            CreateCoachRequest request
    ) {
        if (coachRepository.existsByUserId(account.userId())) {

            throw new BusinessException(
                    ErrorCode.COACH_ALREADY_EXISTS
            );
        }

        validateSpecializations(request.specializations());

        CoachProfile coach = new CoachProfile(
                account.userId(),
                account.displayName(),
                request.description(),
                request.city(),
                request.experienceYears(),
                request.education(),
                request.specializations(),
                clock.instant()
        );

        CoachProfile saved =
                coachRepository.saveAndFlush(coach);

        return CoachResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public CoachResponse getCurrentCoach(UUID userId) {

        CoachProfile coach = coachRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.COACH_NOT_FOUND
                        )
                );

        return CoachResponse.from(coach);
    }

    @Transactional
    public CoachResponse update(
            UUID userId,
            UpdateCoachRequest request
    ) {
        if (request.isEmpty()) {

            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST
            );
        }

        CoachProfile coach = coachRepository
                .findByUserIdForUpdate(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.COACH_NOT_FOUND
                        )
                );

        if (request.specializations() != null) {

            validateSpecializations(
                    request.specializations()
            );

            Set<String> usedSpecializations =
                    offeringRepository.findUsedSpecializations(
                            coach.getId()
                    );

            if (!request.specializations()
                    .containsAll(usedSpecializations)) {

                throw new BusinessException(
                        ErrorCode.SPECIALIZATION_IN_USE
                );
            }
        }

        coach.update(
                request.displayName(),
                request.description(),
                request.city(),
                request.experienceYears(),
                request.education(),
                request.specializations(),
                clock.instant()
        );

        return CoachResponse.from(coach);
    }

    private void validateSpecializations(
            Set<String> specializations
    ) {
        int existingCount = specializationRepository
                .findAllById(specializations)
                .size();

        if (existingCount != specializations.size()) {

            throw new BusinessException(
                    ErrorCode.INVALID_SPECIALIZATION
            );
        }
    }
}