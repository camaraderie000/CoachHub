package com.coachhub.user.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token обязателен")
        @Size(max = 256)
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String refreshToken
) {
    @Override
    public String toString() {
        return "RefreshTokenRequest[REDACTED]";
    }
}