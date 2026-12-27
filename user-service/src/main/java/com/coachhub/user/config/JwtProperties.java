package com.coachhub.user.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank
        String issuer,
        @NotBlank
        String audience,
        @NotNull
        Duration accessTtl,
        @NotNull
        Duration refreshTtl,
        @NotBlank
        String privateKeyPath,
        @NotBlank
        String publicKeyPath

) {
    public JwtProperties {
        if (accessTtl != null && accessTtl.toSeconds() < 1) {
            throw new IllegalArgumentException("Invalid access token TTL");
        }

        if (refreshTtl != null && refreshTtl.toSeconds() < 1) {
            throw new IllegalArgumentException("Invalid refresh token TTL");
        }
    }
}