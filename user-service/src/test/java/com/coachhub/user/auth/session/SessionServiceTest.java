package com.coachhub.user.auth.session;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.dto.LoginRequest;
import com.coachhub.user.auth.dto.TokenResponse;
import com.coachhub.user.auth.service.SessionService;
import com.coachhub.user.config.JwtProperties;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import com.coachhub.user.security.JwtService;
import com.coachhub.user.security.RefreshTokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    private static final String EMAIL = "ivan@example.com";

    private static final String PASSWORD = "StrongPassword123!";

    private static final String PASSWORD_HASH = "password-hash";

    private static final String ACCESS_TOKEN = "access-token";

    private static final String REFRESH_TOKEN = "refresh-token";

    private static final String TOKEN_HASH = "refresh-token-hash";

    private static final UUID USER_ID = UUID.randomUUID();

    private static final UUID FAMILY_ID = UUID.randomUUID();

    private static final Instant NOW =
            Instant.parse("2026-12-27T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshSessionRepository sessionRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenGenerator tokenGenerator;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private User user;

    private SessionService sessionService;

    @BeforeEach
    void setUp() {

        JwtProperties properties = new JwtProperties(
                "coachhub-user-service",
                "coachhub-api",
                Duration.ofMinutes(15),
                Duration.ofDays(30),
                "unused-private-key",
                "unused-public-key"
        );

        sessionService = new SessionService(
                userRepository,
                sessionRepository,
                passwordEncoder,
                jwtService,
                tokenGenerator,
                properties,
                transactionTemplate,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void shouldLoginSuccessfully() {

        mockValidCredentials();
        mockTransaction();
        mockTokenGeneration();

        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        TokenResponse response = sessionService.login(
                new LoginRequest(EMAIL, PASSWORD)
        );

        assertThat(response.accessToken())
                .isEqualTo(ACCESS_TOKEN);

        assertThat(response.refreshToken())
                .isEqualTo(REFRESH_TOKEN);

        assertThat(response.expiresIn()).isEqualTo(900);

        assertThat(response.tokenType()).isEqualTo("Bearer");

        ArgumentCaptor<RefreshSession> captor =
                ArgumentCaptor.forClass(RefreshSession.class);

        verify(sessionRepository)
                .saveAndFlush(captor.capture());

        RefreshSession savedSession = captor.getValue();

        assertThat(savedSession.getUserId())
                .isEqualTo(USER_ID);

        assertThat(savedSession.getStatus())
                .isEqualTo(RefreshSessionStatus.ACTIVE);

        assertThat(savedSession.getFamilyId()).isNotNull();

        assertThat(savedSession.getCreatedAt()).isEqualTo(NOW);

        assertThat(savedSession.getExpiresAt())
                .isEqualTo(NOW.plus(Duration.ofDays(30)));
    }

    @Test
    void shouldNormalizeEmailDuringLogin() {

        mockValidCredentials();
        mockTransaction();
        mockTokenGeneration();

        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        sessionService.login(
                new LoginRequest("  IVAN@EXAMPLE.COM  ", PASSWORD)
        );

        verify(userRepository)
                .findByEmailNormalized(EMAIL);
    }

    @Test
    void shouldRejectUnknownEmail() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                )
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);

        verifyNoInteractions(jwtService, sessionRepository);
    }

    @Test
    void shouldRejectInvalidPassword() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.of(user));

        when(user.getPasswordHash()).thenReturn(PASSWORD_HASH);

        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
                .thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                )
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);

        verifyNoInteractions(jwtService, sessionRepository);
    }

    @Test
    void shouldRejectPasswordLongerThan72Bytes() {

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.login(
                        new LoginRequest(EMAIL, "я".repeat(40))
                )
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);

        verifyNoInteractions(
                userRepository,
                passwordEncoder,
                jwtService,
                sessionRepository
        );
    }

    @Test
    void shouldRejectUnverifiedAccount() {

        mockValidCredentials();
        mockTransaction();

        when(user.getStatus())
                .thenReturn(UserStatus.PENDING_EMAIL);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                )
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_NOT_VERIFIED);

        verifyNoInteractions(jwtService, sessionRepository);
    }

    @Test
    void shouldRejectBlockedAccount() {

        mockValidCredentials();
        mockTransaction();

        when(user.getStatus())
                .thenReturn(UserStatus.BLOCKED);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                )
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.ACCOUNT_BLOCKED);

        verifyNoInteractions(jwtService, sessionRepository);
    }

    @Test
    void shouldRotateRefreshToken() {

        RefreshSession oldSession = createSession(
                NOW.plus(Duration.ofDays(10))
        );

        mockTransaction();
        mockExistingSession(oldSession);
        mockTokenGeneration();

        when(user.getId()).thenReturn(USER_ID);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        TokenResponse response =
                sessionService.refresh("old-token");

        assertThat(response.accessToken())
                .isEqualTo(ACCESS_TOKEN);

        assertThat(response.refreshToken())
                .isEqualTo(REFRESH_TOKEN);

        assertThat(oldSession.getStatus())
                .isEqualTo(RefreshSessionStatus.USED);

        ArgumentCaptor<RefreshSession> captor =
                ArgumentCaptor.forClass(RefreshSession.class);

        verify(sessionRepository, times(2))
                .saveAndFlush(captor.capture());

        RefreshSession newSession = captor.getAllValues().get(1);

        assertThat(newSession.getFamilyId())
                .isEqualTo(FAMILY_ID);

        assertThat(newSession.getStatus())
                .isEqualTo(RefreshSessionStatus.ACTIVE);

        assertThat(newSession.getExpiresAt())
                .isEqualTo(oldSession.getExpiresAt());
    }

    @Test
    void shouldRejectUnknownRefreshToken() {

        mockTransaction();

        when(tokenGenerator.hash("unknown"))
                .thenReturn("unknown-hash");

        when(sessionRepository.findUserIdByTokenHash("unknown-hash"))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.refresh("unknown")
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRevokeFamilyWhenUsedTokenIsSubmittedAgain() {

        RefreshSession session = createSession(
                NOW.plusSeconds(3600)
        );

        session.markUsed();

        mockTransaction();
        mockExistingSession(session);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.refresh("old-token")
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);

        verify(sessionRepository).revokeFamily(
                FAMILY_ID,
                RefreshSessionStatus.ACTIVE,
                RefreshSessionStatus.REVOKED
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectExpiredRefreshToken() {

        RefreshSession session = createSession(NOW);

        mockTransaction();
        mockExistingSession(session);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.refresh("old-token")
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);

        verify(sessionRepository).revokeFamily(
                FAMILY_ID,
                RefreshSessionStatus.ACTIVE,
                RefreshSessionStatus.REVOKED
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectRefreshForBlockedUser() {

        RefreshSession session = createSession(
                NOW.plusSeconds(3600)
        );

        mockTransaction();
        mockExistingSession(session);

        when(user.getStatus()).thenReturn(UserStatus.BLOCKED);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> sessionService.refresh("old-token")
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);

        verify(sessionRepository).revokeFamily(
                FAMILY_ID,
                RefreshSessionStatus.ACTIVE,
                RefreshSessionStatus.REVOKED
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldLogoutSuccessfully() {

        RefreshSession session = createSession(
                NOW.plusSeconds(3600)
        );

        mockVoidTransaction();
        mockExistingSession(session);

        sessionService.logout("old-token");

        verify(sessionRepository).revokeFamily(
                FAMILY_ID,
                RefreshSessionStatus.ACTIVE,
                RefreshSessionStatus.REVOKED
        );
    }

    @Test
    void shouldIgnoreUnknownTokenDuringLogout() {

        mockVoidTransaction();

        when(tokenGenerator.hash("unknown"))
                .thenReturn("unknown-hash");

        when(sessionRepository.findUserIdByTokenHash("unknown-hash"))
                .thenReturn(Optional.empty());

        sessionService.logout("unknown");

        verify(sessionRepository, never())
                .revokeFamily(any(), any(), any());
    }

    private RefreshSession createSession(Instant expiresAt) {

        return new RefreshSession(
                USER_ID,
                FAMILY_ID,
                "old-hash",
                NOW.minusSeconds(3600),
                expiresAt
        );
    }

    private void mockValidCredentials() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(USER_ID);

        when(user.getPasswordHash()).thenReturn(PASSWORD_HASH);

        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
                .thenReturn(true);

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));
    }

    private void mockExistingSession(RefreshSession session) {

        when(tokenGenerator.hash("old-token"))
                .thenReturn("old-hash");

        when(sessionRepository.findUserIdByTokenHash("old-hash"))
                .thenReturn(Optional.of(USER_ID));

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(sessionRepository.findByTokenHash("old-hash"))
                .thenReturn(Optional.of(session));
    }

    private void mockTokenGeneration() {

        when(jwtService.generateAccessToken(user))
                .thenReturn(ACCESS_TOKEN);

        when(tokenGenerator.generate())
                .thenReturn(REFRESH_TOKEN);

        when(tokenGenerator.hash(REFRESH_TOKEN))
                .thenReturn(TOKEN_HASH);
    }

    private void mockTransaction() {

        when(transactionTemplate.execute(
                ArgumentMatchers
                        .<TransactionCallback<TokenResponse>>any()
        )).thenAnswer(invocation -> {

            TransactionCallback<TokenResponse> callback =
                    invocation.getArgument(0);

            return callback.doInTransaction(
                    mock(TransactionStatus.class)
            );
        });
    }

    private void mockVoidTransaction() {

        doAnswer(invocation -> {

            Consumer<TransactionStatus> callback =
                    invocation.getArgument(0);

            callback.accept(mock(TransactionStatus.class));

            return null;

        }).when(transactionTemplate)
                .executeWithoutResult(any());
    }
}