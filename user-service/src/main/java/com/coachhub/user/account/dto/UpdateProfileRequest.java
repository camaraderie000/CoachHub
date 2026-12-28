package com.coachhub.user.account.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateProfileRequest(

        @Size(
                min = 2,
                max = 100,
                message = "Имя должно содержать от 2 до 100 символов"
        )
        String displayName,

        @Size(
                min = 2,
                max = 100,
                message = "Город должен содержать от 2 до 100 символов"
        )
        String city,

        @Size(
                min = 1,
                max = 1000,
                message = "Цели должны содержать от 1 до 1000 символов"
        )
        String goals

) {

    private static final Set<String> ALLOWED_FIELDS = Set.of(
            "displayName",
            "city",
            "goals"
    );

    public UpdateProfileRequest {
        displayName = normalize(displayName);
        city = normalize(city);
        goals = normalize(goals);
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static UpdateProfileRequest fromJson(JsonNode body) {

        if (body == null || !body.isObject() || body.isEmpty()) {
            throw new IllegalArgumentException(
                    "Request body must contain profile fields"
            );
        }

        body.fieldNames().forEachRemaining(field -> {
            if (!ALLOWED_FIELDS.contains(field)) {
                throw new IllegalArgumentException(
                        "Unknown profile field"
                );
            }
        });

        return new UpdateProfileRequest(
                readField(body, "displayName"),
                readField(body, "city"),
                readField(body, "goals")
        );
    }

    public boolean hasAthleteFields() {
        return city != null || goals != null;
    }

    private static String readField(
            JsonNode body,
            String field
    ) {
        JsonNode value = body.get(field);

        if (value == null) {
            return null;
        }

        if (!value.isTextual()) {
            throw new IllegalArgumentException(
                    "Profile field must be a string"
            );
        }

        return value.textValue();
    }

    private static String normalize(String value) {
        return value == null ? null : value.strip();
    }
}