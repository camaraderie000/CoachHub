package com.coachhub.coach.offering.dto;

import com.coachhub.coach.offering.entity.TrainingFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateOfferingRequest(

        @NotBlank(message = "Название услуги обязательно")
        @Size(
                min = 2,
                max = 150,
                message = "Название должно содержать от 2 до 150 символов"
        )
        String title,

        @NotBlank(message = "Специализация обязательна")
        @Size(max = 50)
        @Pattern(regexp = "^[A-Z_]+$")
        String specialization,

        @NotNull(message = "Формат тренировки обязателен")
        TrainingFormat format,

        @NotNull(message = "Продолжительность обязательна")
        @Min(value = 15, message = "Минимум 15 минут")
        @Max(value = 480, message = "Максимум 480 минут")
        Integer durationMinutes,

        @NotNull(message = "Стоимость обязательна")
        @Positive(message = "Стоимость должна быть положительной")
        Long priceMinor

) {

    public CreateOfferingRequest {

        title = title == null
                ? null
                : title.strip();

        specialization = specialization == null
                ? null
                : specialization.strip();
    }
}