package com.coachhub.coach.profile.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateCoachRequest(

        @NotBlank(message = "Описание обязательно")
        @Size(
                min = 10,
                max = 3000,
                message = "Описание должно содержать от 10 до 3000 символов"
        )
        String description,

        @NotBlank(message = "Город обязателен")
        @Size(
                min = 2,
                max = 100,
                message = "Город должен содержать от 2 до 100 символов"
        )
        String city,

        @NotNull(message = "Стаж обязателен")
        @Min(value = 0, message = "Стаж не может быть отрицательным")
        @Max(value = 80, message = "Стаж не может превышать 80 лет")
        Integer experienceYears,

        @NotBlank(message = "Образование обязательно")
        @Size(
                min = 2,
                max = 1000,
                message = "Образование должно содержать от 2 до 1000 символов"
        )
        String education,

        @NotEmpty(message = "Укажите хотя бы одну специализацию")
        @Size(max = 20)
        Set<
                @NotBlank
                @Size(max = 50)
                @Pattern(regexp = "^[A-Z_]+$")
                        String> specializations

) {

    public CreateCoachRequest {
        description = normalize(description);
        city = normalize(city);
        education = normalize(education);
    }

    private static String normalize(String value) {
        return value == null ? null : value.strip();
    }
}