package com.coachhub.user.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record RegisterRequest(

        @NotBlank(message = "Email обязателен")
        @Email(message = "Некорректный формат email")
        @Size(max = 254, message = "Email не должен превышать 254 символа")
        String email,

        @NotBlank(message = "Пароль обязателен")
        @Size(
                min = 12,
                max = 72,
                message = "Пароль должен содержать от 12 до 72 символов"
        )
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String password,

        @NotBlank(message = "Имя обязательно")
        @Size(
                min = 2,
                max = 100,
                message = "Имя должно содержать от 2 до 100 символов"
        )
        String displayName,

        @NotNull(message = "Роль обязательна")
        RegistrationRole role

) {

    public RegisterRequest {
        email = email == null ? null : email.strip();
        displayName = displayName == null ? null : displayName.strip();
    }

    @JsonIgnore
    @AssertTrue(message = "Пароль не должен превышать 72 байта UTF-8")
    public boolean isPasswordLengthValid() {

        return password == null
                || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "RegisterRequest[role=" + role + "]";
    }
}