package com.coachhub.user.auth.verification;

import com.coachhub.user.config.EmailVerificationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Component
public class VerificationCodeHasher {
    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec secretKey;

    public VerificationCodeHasher(
            EmailVerificationProperties properties
    ) {
        byte[] key = Base64.getDecoder()
                .decode(properties.secret());

        if (key.length < 32) {
            throw new IllegalArgumentException(
                    "Verification secret must contain at least 32 bytes"
            );
        }

        this.secretKey = new SecretKeySpec(key, ALGORITHM);
    }

    public String hash(
            UUID userId,
            String code
    ) {
        return calculateHash(
                "email-verification:" + userId + ":" + code
        );
    }

    public String hashPasswordReset(
            UUID userId,
            String passwordHash,
            String code
    ) {
        return calculateHash(
                "password-reset:"
                        + userId
                        + ":"
                        + passwordHash
                        + ":"
                        + code
        );
    }

    public String hashEmail(String normalizedEmail) {
        return calculateHash(
                "login-limit:" + normalizedEmail
        );
    }

    private String calculateHash(String value) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);

            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                    value.getBytes(StandardCharsets.UTF_8)
            );
            return HexFormat.of().formatHex(hash);

        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Unable to calculate verification hash",
                    exception
            );
        }
    }
}