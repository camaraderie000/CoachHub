package com.coachhub.user.security;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenGeneratorTest {

    private final RefreshTokenGenerator generator =
            new RefreshTokenGenerator();

    @Test
    void shouldGenerateRefreshToken() {

        String token = generator.generate();

        assertThat(token)
                .isNotBlank()
                .hasSize(43);
    }

    @Test
    void shouldGenerate32RandomBytes() {

        String token = generator.generate();

        byte[] bytes = Base64.getUrlDecoder().decode(token);

        assertThat(bytes).hasSize(32);
    }

    @Test
    void shouldGenerateDifferentTokens() {

        String firstToken = generator.generate();

        String secondToken = generator.generate();

        assertThat(firstToken)
                .isNotEqualTo(secondToken);
    }

    @Test
    void shouldGenerateUrlSafeToken() {

        String token = generator.generate();

        assertThat(token)
                .matches("[A-Za-z0-9_-]{43}");
    }

    @Test
    void shouldGenerateSameHashForSameToken() {

        String token = generator.generate();

        String firstHash = generator.hash(token);

        String secondHash = generator.hash(token);

        assertThat(firstHash).isEqualTo(secondHash);
    }

    @Test
    void shouldGenerateDifferentHashesForDifferentTokens() {

        String firstHash = generator.hash("first-token");

        String secondHash = generator.hash("second-token");

        assertThat(firstHash).isNotEqualTo(secondHash);
    }

    @Test
    void shouldHashRefreshToken() {

        String token = generator.generate();

        String hash = generator.hash(token);

        assertThat(hash)
                .hasSize(64)
                .matches("[a-f0-9]{64}")
                .isNotEqualTo(token);
    }
}