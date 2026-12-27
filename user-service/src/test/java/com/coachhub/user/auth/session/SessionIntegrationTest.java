package com.coachhub.user.auth.session;

import com.coachhub.user.TestcontainersConfiguration;
import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.dto.TokenResponse;
import com.coachhub.user.auth.service.SessionService;
import com.coachhub.user.config.JwtProperties;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import com.coachhub.user.security.RefreshTokenGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class SessionIntegrationTest {

    private static final String PASSWORD = "StrongPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshSessionRepository sessionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RefreshTokenGenerator tokenGenerator;

    @Autowired
    private SessionService sessionService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtProperties properties;

    @Autowired
    private Clock clock;

    private String email;

    private UUID userId;

    @BeforeEach
    void setUp() {

        email = UUID.randomUUID() + "@example.com";

        User user = new User(
                email,
                email,
                passwordEncoder.encode(PASSWORD),
                "Иван Петров",
                UserRole.ATHLETE,
                clock.instant()
        );

        userId = userRepository.saveAndFlush(user).getId();
    }

    @Test
    void shouldLoginAndReturnTokens() throws Exception {

        activateUser();

        TokenResponse tokens = login();

        assertThat(tokens.accessToken()).isNotBlank();
        assertThat(tokens.refreshToken()).isNotBlank();
        assertThat(tokens.expiresIn()).isEqualTo(900);

        var jwt = jwtDecoder.decode(tokens.accessToken());

        assertThat(jwt.getSubject())
                .isEqualTo(userId.toString());

        assertThat(jwt.getClaimAsStringList("roles"))
                .containsExactly("ATHLETE");

        RefreshSession session = findSession(
                tokens.refreshToken()
        );

        assertThat(session.getUserId()).isEqualTo(userId);

        assertThat(session.getStatus())
                .isEqualTo(RefreshSessionStatus.ACTIVE);

        assertThat(sessionRepository.findByTokenHash(
                tokens.refreshToken()
        )).isEmpty();
    }

    @Test
    void shouldRejectUnverifiedUser() throws Exception {

        loginRequest(PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code")
                        .value("EMAIL_NOT_VERIFIED"));
    }

    @Test
    void shouldRejectInvalidPassword() throws Exception {

        activateUser();

        loginRequest("IncorrectPassword123!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CREDENTIALS"));
    }

    @Test
    void shouldRejectRequestWithoutJwt() throws Exception {

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void shouldReturnCurrentUser() throws Exception {

        activateUser();

        TokenResponse tokens = login();

        profileRequest(tokens.accessToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(userId.toString()))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void shouldRejectInvalidJwtSignature() throws Exception {

        activateUser();

        TokenResponse tokens = login();

        String[] parts = tokens.accessToken().split("\\.");

        char replacement =
                parts[2].charAt(0) == 'A' ? 'B' : 'A';

        String invalidToken = parts[0]
                + "."
                + parts[1]
                + "."
                + replacement
                + parts[2].substring(1);

        profileRequest(invalidToken)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectExpiredJwt() throws Exception {

        String token = createTestJwt(
                properties.issuer(),
                properties.audience(),
                clock.instant().minusSeconds(60)
        );

        profileRequest(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectWrongIssuer() throws Exception {

        String token = createTestJwt(
                "other-service",
                properties.audience(),
                clock.instant().plusSeconds(900)
        );

        profileRequest(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectWrongAudience() throws Exception {

        String token = createTestJwt(
                properties.issuer(),
                "other-api",
                clock.instant().plusSeconds(900)
        );

        profileRequest(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRotateRefreshToken() throws Exception {

        activateUser();

        TokenResponse first = login();

        TokenResponse second = refresh(first.refreshToken());

        assertThat(second.refreshToken())
                .isNotEqualTo(first.refreshToken());

        assertThat(second.accessToken())
                .isNotEqualTo(first.accessToken());

        RefreshSession oldSession = findSession(
                first.refreshToken()
        );

        RefreshSession newSession = findSession(
                second.refreshToken()
        );

        assertThat(oldSession.getStatus())
                .isEqualTo(RefreshSessionStatus.USED);

        assertThat(newSession.getStatus())
                .isEqualTo(RefreshSessionStatus.ACTIVE);

        assertThat(newSession.getFamilyId())
                .isEqualTo(oldSession.getFamilyId());

        assertThat(newSession.getExpiresAt())
                .isEqualTo(oldSession.getExpiresAt());
    }

    @Test
    void shouldRevokeFamilyAfterRefreshTokenReuse()
            throws Exception {

        activateUser();

        TokenResponse first = login();

        TokenResponse second = refresh(first.refreshToken());

        refreshRequest(first.refreshToken())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REFRESH_TOKEN"));

        assertThat(findSession(second.refreshToken()).getStatus())
                .isEqualTo(RefreshSessionStatus.REVOKED);

        refreshRequest(second.refreshToken())
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldLogoutAndRejectRefresh() throws Exception {

        activateUser();

        TokenResponse tokens = login();

        logoutRequest(tokens.refreshToken())
                .andExpect(status().isNoContent());

        logoutRequest(tokens.refreshToken())
                .andExpect(status().isNoContent());

        refreshRequest(tokens.refreshToken())
                .andExpect(status().isUnauthorized());

        assertThat(findSession(tokens.refreshToken()).getStatus())
                .isEqualTo(RefreshSessionStatus.REVOKED);
    }

    @Test
    void shouldKeepAnotherSessionAfterLogout() throws Exception {

        activateUser();

        TokenResponse first = login();

        TokenResponse second = login();

        logoutRequest(first.refreshToken())
                .andExpect(status().isNoContent());

        refreshRequest(second.refreshToken())
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectRefreshForBlockedUser() throws Exception {

        activateUser();

        TokenResponse tokens = login();

        userRepository.updateStatusIfCurrent(
                userId,
                UserStatus.ACTIVE,
                UserStatus.BLOCKED,
                clock.instant()
        );

        refreshRequest(tokens.refreshToken())
                .andExpect(status().isUnauthorized());

        assertThat(findSession(tokens.refreshToken()).getStatus())
                .isEqualTo(RefreshSessionStatus.REVOKED);
    }

    @Test
    void shouldRejectBlockedUserWithPreviouslyIssuedJwt()
            throws Exception {

        activateUser();

        TokenResponse tokens = login();

        userRepository.updateStatusIfCurrent(
                userId,
                UserStatus.ACTIVE,
                UserStatus.BLOCKED,
                clock.instant()
        );

        profileRequest(tokens.accessToken())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code")
                        .value("ACCOUNT_BLOCKED"));
    }

    @Test
    void shouldHandleConcurrentRefresh() throws Exception {

        activateUser();

        TokenResponse tokens = login();

        CountDownLatch ready = new CountDownLatch(2);

        CountDownLatch start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {

            var first = executor.submit(() ->
                    attemptRefresh(
                            tokens.refreshToken(),
                            ready,
                            start
                    )
            );

            var second = executor.submit(() ->
                    attemptRefresh(
                            tokens.refreshToken(),
                            ready,
                            start
                    )
            );

            boolean bothReady = ready.await(10, TimeUnit.SECONDS);

            start.countDown();

            assertThat(bothReady).isTrue();

            TokenResponse firstResult =
                    first.get(15, TimeUnit.SECONDS);

            TokenResponse secondResult =
                    second.get(15, TimeUnit.SECONDS);

            assertThat(
                    (firstResult == null) != (secondResult == null)
            ).isTrue();

            TokenResponse successfulResult =
                    firstResult != null ? firstResult : secondResult;

            RefreshSession createdSession = findSession(
                    successfulResult.refreshToken()
            );

            assertThat(createdSession.getStatus())
                    .isEqualTo(RefreshSessionStatus.REVOKED);
        }
    }

    private String createTestJwt(
            String issuer,
            String audience,
            Instant expiresAt
    ) {

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(userId.toString())
                .audience(List.of(audience))
                .issuedAt(expiresAt.minusSeconds(900))
                .expiresAt(expiresAt)
                .claim("roles", List.of("ATHLETE"))
                .build();

        JwsHeader header = JwsHeader
                .with(SignatureAlgorithm.RS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    private TokenResponse attemptRefresh(
            String token,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Start timeout");
        }

        try {

            return sessionService.refresh(token);

        } catch (BusinessException exception) {

            if (exception.getErrorCode()
                    != ErrorCode.INVALID_REFRESH_TOKEN) {

                throw exception;
            }

            return null;
        }
    }

    private void activateUser() {

        int updated = userRepository.updateStatusIfCurrent(
                userId,
                UserStatus.PENDING_EMAIL,
                UserStatus.ACTIVE,
                clock.instant()
        );

        assertThat(updated).isEqualTo(1);
    }

    private RefreshSession findSession(String token) {

        return sessionRepository.findByTokenHash(
                tokenGenerator.hash(token)
        ).orElseThrow();
    }

    private ResultActions profileRequest(String token)
            throws Exception {

        return mockMvc.perform(
                get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
        );
    }

    private TokenResponse login() throws Exception {

        String response = loginRequest(PASSWORD)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readValue(
                response,
                TokenResponse.class
        );
    }

    private ResultActions loginRequest(String password)
            throws Exception {

        return mockMvc.perform(
                post("/api/v1/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of(
                                        "email", email,
                                        "password", password
                                )
                        ))
        );
    }

    private TokenResponse refresh(String token)
            throws Exception {

        String response = refreshRequest(token)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readValue(
                response,
                TokenResponse.class
        );
    }

    private ResultActions refreshRequest(String token)
            throws Exception {

        return mockMvc.perform(
                post("/api/v1/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("refreshToken", token)
                        ))
        );
    }

    private ResultActions logoutRequest(String token)
            throws Exception {

        return mockMvc.perform(
                post("/api/v1/auth/logout")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("refreshToken", token)
                        ))
        );
    }
}