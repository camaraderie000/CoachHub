package com.coachhub.coach.offering.dto;

import com.coachhub.coach.offering.entity.TrainingFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateOfferingRequest(

        @Size(
                min = 2,
                max = 150,
                message = "Название должно содержать от 2 до 150 символов"
        )
        String title,

        @Size(min = 1, max = 50)
        @Pattern(regexp = "^[A-Z_]+$")
        String specialization,

        TrainingFormat format,

        @Min(value = 15, message = "Минимум 15 минут")
        @Max(value = 480, message = "Максимум 480 минут")
        Integer durationMinutes,

        @Positive(message = "Стоимость должна быть положительной")
        Long priceMinor,

        Boolean active

) {

    public UpdateOfferingRequest {

        title = title == null
                ? null
                : title.strip();

        specialization = specialization == null
                ? null
                : specialization.strip();
    }

    public boolean isEmpty() {

        return title == null
                && specialization == null
                && format == null
                && durationMinutes == null
                && priceMinor == null
                && active == null;
    }
}