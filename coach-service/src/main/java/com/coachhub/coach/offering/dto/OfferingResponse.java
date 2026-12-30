package com.coachhub.coach.offering.dto;

import com.coachhub.coach.offering.entity.Offering;
import com.coachhub.coach.offering.entity.TrainingFormat;

import java.time.Instant;
import java.util.UUID;

public record OfferingResponse(

        UUID id,

        UUID coachId,

        String title,

        String specialization,

        TrainingFormat format,

        int durationMinutes,

        long priceMinor,

        String currency,

        boolean active,

        Instant createdAt,

        Instant updatedAt

) {

    public static OfferingResponse from(Offering offering) {

        return new OfferingResponse(
                offering.getId(),
                offering.getCoachId(),
                offering.getTitle(),
                offering.getSpecializationCode(),
                offering.getFormat(),
                offering.getDurationMinutes(),
                offering.getPriceMinor(),
                offering.getCurrency(),
                offering.isActive(),
                offering.getCreatedAt(),
                offering.getUpdatedAt()
        );
    }
}