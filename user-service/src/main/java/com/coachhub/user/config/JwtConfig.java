package com.coachhub.user.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ResourceLoader;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.io.IOException;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    @Bean
    @Profile("!test")
    public KeyPair jwtKeyPair(
            JwtProperties properties,
            ResourceLoader resourceLoader
    ) throws IOException {

        RSAPublicKey publicKey;

        RSAPrivateKey privateKey;

        try (var publicStream = resourceLoader
                .getResource(properties.publicKeyPath())
                .getInputStream();

             var privateStream = resourceLoader
                     .getResource(properties.privateKeyPath())
                     .getInputStream()) {

            publicKey = RsaKeyConverters.x509()
                    .convert(publicStream);

            privateKey = RsaKeyConverters.pkcs8()
                    .convert(privateStream);
        }

        if (publicKey == null
                || privateKey == null
                || !publicKey.getModulus()
                .equals(privateKey.getModulus())) {

            throw new IllegalStateException(
                    "Invalid JWT RSA key pair"
            );
        }

        return new KeyPair(publicKey, privateKey);
    }

    @Bean
    public JwtEncoder jwtEncoder(KeyPair jwtKeyPair) {
        RSAKey rsaKey = new RSAKey.Builder(
                (RSAPublicKey) jwtKeyPair.getPublic()
        )
                .privateKey((RSAPrivateKey) jwtKeyPair.getPrivate())
                .build();

        var jwkSource = new ImmutableJWKSet<SecurityContext>(
                new JWKSet(rsaKey)
        );

        return new NimbusJwtEncoder(jwkSource);
    }

    @Bean
    public JwtDecoder jwtDecoder(
            KeyPair jwtKeyPair,
            JwtProperties properties,
            Clock clock
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withPublicKey(
                        (RSAPublicKey) jwtKeyPair.getPublic()
                )
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();

        JwtTimestampValidator timestampValidator =
                new JwtTimestampValidator(Duration.ZERO);

        timestampValidator.setClock(clock);

        JwtIssuerValidator issuerValidator =
                new JwtIssuerValidator(properties.issuer());

        OAuth2TokenValidator<Jwt> claimsValidator = jwt -> {
            if (jwt.getExpiresAt() == null
                    || !jwt.getExpiresAt().isAfter(clock.instant())
                    || jwt.getAudience() == null
                    || !jwt.getAudience().contains(properties.audience())
                    || jwt.getSubject() == null) {

                return invalidToken();
            }

            try {

                UUID.fromString(jwt.getSubject());

                return OAuth2TokenValidatorResult.success();

            } catch (IllegalArgumentException exception) {

                return invalidToken();
            }
        };
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        timestampValidator,
                        issuerValidator,
                        claimsValidator
                )
        );
        return decoder;
    }

    private OAuth2TokenValidatorResult invalidToken() {
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        "Invalid token claims",
                        null
                )
        );
    }
}