package com.coachhub.user.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record ForgotPasswordRequest(
        @NotBlank(message = "Email обязателен")
        @Email(message = "Некорректный email")
        @Size(
                max = 254,
                message = "Email не должен превышать 254 символа"
        )
        String email
) {
    public ForgotPasswordRequest {
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }
}