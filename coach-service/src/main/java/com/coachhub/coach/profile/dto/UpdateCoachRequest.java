package com.coachhub.coach.profile.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateCoachRequest(

        @Size(
                min = 2,
                max = 100,
                message = "Имя должно содержать от 2 до 100 символов"
        )
        String displayName,

        @Size(
                min = 10,
                max = 3000,
                message = "Описание должно содержать от 10 до 3000 символов"
        )
        String description,

        @Size(
                min = 2,
                max = 100,
                message = "Город должен содержать от 2 до 100 символов"
        )
        String city,

        @Min(value = 0, message = "Стаж не может быть отрицательным")
        @Max(value = 80, message = "Стаж не может превышать 80 лет")
        Integer experienceYears,

        @Size(
                min = 2,
                max = 1000,
                message = "Образование должно содержать от 2 до 1000 символов"
        )
        String education,

        @Size(min = 1, max = 20)
        Set<
                @NotBlank
                @Size(max = 50)
                @Pattern(regexp = "^[A-Z_]+$")
                        String> specializations

) {

    public UpdateCoachRequest {
        displayName = normalize(displayName);
        description = normalize(description);
        city = normalize(city);
        education = normalize(education);
    }

    public boolean isEmpty() {
        return displayName == null
                && description == null
                && city == null
                && experienceYears == null
                && education == null
                && specializations == null;
    }

    private static String normalize(String value) {
        return value == null ? null : value.strip();
    }
}