package com.coachhub.coach.specialization.dto;

import com.coachhub.coach.specialization.entity.Specialization;

public record SpecializationResponse(

        String code,

        String name

) {

    public static SpecializationResponse from(
            Specialization specialization
    ) {
        return new SpecializationResponse(
                specialization.getCode(),
                specialization.getName()
        );
    }
}