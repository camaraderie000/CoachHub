package com.coachhub.user.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public record ResetPasswordRequest(
        @NotBlank(message = "Email обязателен")
        @Email(message = "Некорректный email")
        @Size(max = 254)
        String email,

        @NotBlank(message = "Код восстановления обязателен")
        @Pattern(
                regexp = "^[0-9]{6}$",
                message = "Код должен состоять из 6 цифр"
        )
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String code,

        @NotBlank(message = "Новый пароль обязателен")
        @Size(
                min = 12,
                max = 72,
                message = "Пароль должен содержать от 12 до 72 символов"
        )
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String newPassword

) {
    public ResetPasswordRequest {
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }

    @JsonIgnore
    @AssertTrue(
            message = "Пароль не должен превышать 72 байта UTF-8"
    )
    public boolean isNewPasswordLengthValid() {
        return newPassword == null
                || newPassword.getBytes(
                StandardCharsets.UTF_8
        ).length <= 72;
    }

    @Override
    public String toString() {
        return "ResetPasswordRequest[REDACTED]";
    }
}