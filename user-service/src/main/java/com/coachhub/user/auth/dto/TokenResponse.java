package com.coachhub.user.auth.dto;

public record TokenResponse(
        String accessToken,
        String refreshToken,
        long expiresIn,
        String tokenType
) {
    @Override
    public String toString() {
        return "TokenResponse[REDACTED]";
    }
}