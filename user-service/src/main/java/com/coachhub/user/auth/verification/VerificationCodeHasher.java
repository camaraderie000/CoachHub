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
                    "Email verification secret must contain at least 32 bytes"
            );
        }
        this.secretKey = new SecretKeySpec(key, ALGORITHM);
    }

    public String hash(UUID userId, String code) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(secretKey);
            String value = "email-verification:" + userId + ":" + code;
            byte[] hash = mac.doFinal(
                    value.getBytes(StandardCharsets.UTF_8)
            );
            return HexFormat.of().formatHex(hash);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Unable to hash verification code",
                    exception
            );
        }
    }
}