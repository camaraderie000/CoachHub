package com.coachhub.user.security;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private static final UUID USER_ID = UUID.fromString(
            "85de7d37-3a19-456b-9f4f-fae2e6a3b744"
    );

    private static final Instant NOW =
            Instant.parse("2026-12-27T10:00:00Z");

    private static final String ISSUER =
            "coachhub-user-service";

    private static final String AUDIENCE =
            "coachhub-api";

    @Mock
    private JwtEncoder jwtEncoder;

    @Mock
    private User user;

    @Mock
    private Jwt encodedJwt;

    private JwtService jwtService;

    @BeforeEach
    void setUp() {

        JwtProperties properties = new JwtProperties(
                ISSUER,
                AUDIENCE,
                Duration.ofMinutes(15),
                Duration.ofDays(30),
                "unused-private-key",
                "unused-public-key"
        );

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

        jwtService = new JwtService(
                jwtEncoder,
                properties,
                clock
        );

        when(user.getId()).thenReturn(USER_ID);

        when(user.getRoles())
                .thenReturn(Set.of(UserRole.ATHLETE));

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(encodedJwt);

        when(encodedJwt.getTokenValue())
                .thenReturn("encoded-access-token");
    }

    @Test
    void shouldGenerateAccessToken() {

        String token = jwtService.generateAccessToken(user);

        assertThat(token).isEqualTo("encoded-access-token");

        verify(jwtEncoder).encode(any(JwtEncoderParameters.class));
    }

    @Test
    void shouldUseUserIdAsSubject() {

        jwtService.generateAccessToken(user);

        JwtClaimsSet claims = captureParameters().getClaims();

        assertThat(claims.getSubject())
                .isEqualTo(USER_ID.toString());
    }

    @Test
    void shouldSetCorrectIssuer() {

        jwtService.generateAccessToken(user);

        JwtClaimsSet claims = captureParameters().getClaims();

        assertThat(claims.getClaims().get("iss"))
                .isEqualTo(ISSUER);
    }

    @Test
    void shouldSetCorrectAudience() {

        jwtService.generateAccessToken(user);

        JwtClaimsSet claims = captureParameters().getClaims();

        assertThat(claims.getAudience())
                .containsExactly(AUDIENCE);
    }

    @Test
    void shouldSetExpirationTime() {

        jwtService.generateAccessToken(user);

        JwtClaimsSet claims = captureParameters().getClaims();

        assertThat(claims.getIssuedAt()).isEqualTo(NOW);

        assertThat(claims.getExpiresAt())
                .isEqualTo(NOW.plus(Duration.ofMinutes(15)));
    }

    @Test
    void shouldIncludeUserRoles() {

        when(user.getRoles()).thenReturn(
                Set.of(UserRole.ATHLETE, UserRole.COACH)
        );

        jwtService.generateAccessToken(user);

        JwtClaimsSet claims = captureParameters().getClaims();

        assertThat(claims.getClaimAsStringList("roles"))
                .containsExactlyInAnyOrder("ATHLETE", "COACH");
    }

    @Test
    void shouldUseRs256Algorithm() {

        jwtService.generateAccessToken(user);

        JwtEncoderParameters parameters = captureParameters();

        assertThat(parameters.getJwsHeader()).isNotNull();

        assertThat(parameters.getJwsHeader().getAlgorithm())
                .isEqualTo(SignatureAlgorithm.RS256);
    }

    @Test
    void shouldNotIncludeSensitiveData() {

        jwtService.generateAccessToken(user);

        JwtClaimsSet claims = captureParameters().getClaims();

        assertThat(claims.getClaims())
                .doesNotContainKeys(
                        "password",
                        "passwordHash",
                        "email",
                        "refreshToken"
                );
    }

    @Test
    void shouldGenerateUniqueTokenId() {

        jwtService.generateAccessToken(user);

        jwtService.generateAccessToken(user);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(JwtEncoderParameters.class);

        verify(jwtEncoder, times(2)).encode(captor.capture());

        String firstId = captor.getAllValues()
                .get(0)
                .getClaims()
                .getId();

        String secondId = captor.getAllValues()
                .get(1)
                .getClaims()
                .getId();

        assertThat(firstId)
                .isNotBlank()
                .isNotEqualTo(secondId);
    }

    private JwtEncoderParameters captureParameters() {

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(JwtEncoderParameters.class);

        verify(jwtEncoder).encode(captor.capture());

        return captor.getValue();
    }
}