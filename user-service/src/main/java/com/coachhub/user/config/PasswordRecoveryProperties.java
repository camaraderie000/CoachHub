package com.coachhub.user.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.password-recovery")
public record PasswordRecoveryProperties(
        @Min(1)
        @DefaultValue("600")
        int codeTtlSeconds,

        @Min(1)
        @DefaultValue("60")
        int resendCooldownSeconds,

        @Min(1)
        @DefaultValue("5")
        int maxAttempts,

        @Min(1)
        @DefaultValue("5")
        int loginMaxAttempts,

        @Min(1)
        @DefaultValue("60")
        int loginWindowSeconds

) {
}