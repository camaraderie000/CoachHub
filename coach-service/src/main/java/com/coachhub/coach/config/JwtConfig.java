package com.coachhub.coach.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPublicKey;
import java.util.Objects;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    @Bean
    public JwtDecoder jwtDecoder(
            JwtProperties properties
    ) throws IOException {

        RSAPublicKey publicKey;

        try (InputStream inputStream =
                     properties.publicKey().getInputStream()) {

            publicKey = Objects.requireNonNull(
                    RsaKeyConverters.x509()
                            .convert(inputStream)
            );
        }

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withPublicKey(publicKey)
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();

        OAuth2TokenValidator<Jwt> issuerValidator =
                JwtValidators.createDefaultWithIssuer(
                        properties.issuer()
                );

        OAuth2TokenValidator<Jwt> audienceValidator =
                jwt -> {

                    if (jwt.getAudience() != null
                            && jwt.getAudience().contains(
                            properties.audience()
                    )) {

                        return OAuth2TokenValidatorResult.success();
                    }

                    return invalidToken("Invalid audience");
                };

        OAuth2TokenValidator<Jwt> subjectValidator =
                jwt -> {

                    if (jwt.getSubject() == null
                            || jwt.getExpiresAt() == null) {

                        return invalidToken(
                                "Missing required claims"
                        );
                    }

                    try {

                        UUID userId = UUID.fromString(
                                jwt.getSubject()
                        );

                        if (!userId.toString().equalsIgnoreCase(
                                jwt.getSubject()
                        )) {
                            return invalidToken("Invalid subject");
                        }

                        return OAuth2TokenValidatorResult.success();

                    } catch (IllegalArgumentException exception) {

                        return invalidToken("Invalid subject");
                    }
                };

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        issuerValidator,
                        audienceValidator,
                        subjectValidator
                )
        );

        return decoder;
    }

    private OAuth2TokenValidatorResult invalidToken(
            String message
    ) {
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        message,
                        null
                )
        );
    }
}