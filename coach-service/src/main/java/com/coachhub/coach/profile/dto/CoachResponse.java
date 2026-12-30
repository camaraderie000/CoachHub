package com.coachhub.coach.profile.dto;

import com.coachhub.coach.profile.entity.CoachProfile;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record CoachResponse(

        UUID id,

        UUID userId,

        String displayName,

        String description,

        String city,

        int experienceYears,

        String education,

        Set<String> specializations,

        Instant createdAt,

        Instant updatedAt

) {

    public static CoachResponse from(CoachProfile coach) {

        return new CoachResponse(
                coach.getId(),
                coach.getUserId(),
                coach.getDisplayName(),
                coach.getDescription(),
                coach.getCity(),
                coach.getExperienceYears(),
                coach.getEducation(),
                coach.getSpecializations(),
                coach.getCreatedAt(),
                coach.getUpdatedAt()
        );
    }
}