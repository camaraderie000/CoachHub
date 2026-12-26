package com.coachhub.user.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.email-verification")
public record EmailVerificationProperties(
        @Min(1)
        int codeTtlSeconds,
        @Min(1)
        int resendCooldownSeconds,
        @Min(1)
        int maxAttempts,
        @NotBlank
        String secret
) {
    @Override
    public String toString() {
        return "EmailVerificationProperties[secret=REDACTED]";
    }
}