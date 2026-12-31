package com.coachhub.coach.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.minio")
public record MinioProperties(
        @NotBlank
        String endpoint,
        @NotBlank
        String accessKey,
        @NotBlank
        String secretKey,
        @NotBlank
        String bucket,
        @NotNull
        DataSize maxFileSize,
        @NotNull
        Duration connectTimeout,
        @NotNull
        Duration readTimeout,
        @NotNull
        Duration writeTimeout
) {
    @AssertTrue(message = "Invalid MinIO file size limit")
    public boolean isFileSizeValid() {

        return maxFileSize != null
                && maxFileSize.toBytes() > 0
                && maxFileSize.toBytes()
                <= DataSize.ofMegabytes(5).toBytes();
    }

    @AssertTrue(message = "Invalid MinIO timeout configuration")
    public boolean isTimeoutConfigurationValid() {

        return isValidTimeout(connectTimeout)
                && isValidTimeout(readTimeout)
                && isValidTimeout(writeTimeout);
    }

    private boolean isValidTimeout(Duration duration) {

        return duration != null
                && duration.toMillis() > 0
                && duration.toMillis() <= Integer.MAX_VALUE;
    }

    @Override
    public String toString() {
        return "MinioProperties[credentials=REDACTED]";
    }
}