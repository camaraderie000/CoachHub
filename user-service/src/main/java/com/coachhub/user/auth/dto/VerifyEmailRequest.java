package com.coachhub.user.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerifyEmailRequest(
        @NotBlank(message = "Email обязателен")
        @Email(message = "Некорректный формат email")
        @Size(max = 254)
        String email,

        @NotBlank(message = "Код подтверждения обязателен")
        @Pattern(
                regexp = "[0-9]{6}",
                message = "Код должен содержать 6 цифр"
        )
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String code

) {

    public VerifyEmailRequest {
        email = email == null ? null : email.strip();
    }

    @Override
    public String toString() {
        return "VerifyEmailRequest[code=REDACTED]";
    }
}