package com.coachhub.user.auth.service;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.dto.RegisterRequest;
import com.coachhub.user.auth.dto.RegisterResponse;
import com.coachhub.user.auth.dto.RegistrationRole;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "ivan@example.com";

    private static final String PASSWORD = "StrongPassword123!";

    private static final String PASSWORD_HASH = "encoded-password";

    private static final String DISPLAY_NAME = "Иван Петров";

    private static final UUID USER_ID = UUID.fromString(
            "a4be72c2-1430-4ac5-a565-0ba93fd27931"
    );

    private static final Instant NOW =
            Instant.parse("2026-12-26T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                clock
        );
    }

    @Test
    void shouldRegisterAthleteSuccessfully() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        mockSuccessfulRegistration();

        RegisterResponse response = authService.register(request);

        assertThat(response.id()).isEqualTo(USER_ID);
        assertThat(response.email()).isEqualTo(EMAIL);
        assertThat(response.displayName()).isEqualTo(DISPLAY_NAME);
        assertThat(response.status()).isEqualTo(UserStatus.PENDING_EMAIL);
        assertThat(response.roles()).containsExactly(UserRole.ATHLETE);

        verify(userRepository).existsByEmailNormalized(EMAIL);
        verify(passwordEncoder).encode(PASSWORD);
        verify(userRepository).saveAndFlush(any(User.class));
    }

    @Test
    void shouldRegisterCoachSuccessfully() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.COACH
        );

        mockSuccessfulRegistration();

        RegisterResponse response = authService.register(request);

        assertThat(response.id()).isEqualTo(USER_ID);
        assertThat(response.email()).isEqualTo(EMAIL);
        assertThat(response.displayName()).isEqualTo(DISPLAY_NAME);
        assertThat(response.status()).isEqualTo(UserStatus.PENDING_EMAIL);
        assertThat(response.roles()).containsExactly(UserRole.COACH);

        verify(userRepository).saveAndFlush(any(User.class));
    }

    @Test
    void shouldNormalizeEmailBeforeCheckingExistence() {

        RegisterRequest request = createRequest(
                "  Ivan@Example.COM  ",
                RegistrationRole.ATHLETE
        );

        mockSuccessfulRegistration();

        authService.register(request);

        verify(userRepository).existsByEmailNormalized(
                "ivan@example.com"
        );

        User savedUser = captureSavedUser();

        assertThat(savedUser.getEmailNormalized())
                .isEqualTo("ivan@example.com");

        assertThat(savedUser.getEmail())
                .isEqualTo("Ivan@Example.COM");
    }

    @Test
    void shouldThrowBusinessExceptionWhenEmailAlreadyExists() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        when(userRepository.existsByEmailNormalized(EMAIL))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.register(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);

        assertThat(exception.getMessage())
                .isEqualTo("Пользователь с таким email уже существует");

        verify(userRepository).existsByEmailNormalized(EMAIL);

        verifyNoInteractions(passwordEncoder);

        verify(userRepository, never())
                .saveAndFlush(any(User.class));
    }

    @Test
    void shouldRejectDuplicateEmailIgnoringCase() {

        RegisterRequest request = createRequest(
                "IVAN@EXAMPLE.COM",
                RegistrationRole.COACH
        );

        when(userRepository.existsByEmailNormalized(EMAIL))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.register(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);

        verify(userRepository).existsByEmailNormalized(EMAIL);

        verifyNoInteractions(passwordEncoder);

        verify(userRepository, never())
                .saveAndFlush(any(User.class));
    }

    @Test
    void shouldEncodePasswordBeforeSavingUser() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        mockSuccessfulRegistration();

        authService.register(request);

        verify(passwordEncoder).encode(PASSWORD);

        User savedUser = captureSavedUser();

        Object storedPasswordHash = ReflectionTestUtils.getField(
                savedUser,
                "passwordHash"
        );

        assertThat(storedPasswordHash)
                .isEqualTo(PASSWORD_HASH)
                .isNotEqualTo(PASSWORD);
    }

    @Test
    void shouldCreateUserWithPendingEmailStatus() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        mockSuccessfulRegistration();

        authService.register(request);

        User savedUser = captureSavedUser();

        assertThat(savedUser.getStatus())
                .isEqualTo(UserStatus.PENDING_EMAIL);
    }

    @Test
    void shouldUseInjectedClockForTimestamps() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        mockSuccessfulRegistration();

        authService.register(request);

        User savedUser = captureSavedUser();

        assertThat(savedUser.getCreatedAt()).isEqualTo(NOW);
        assertThat(savedUser.getUpdatedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @EnumSource(RegistrationRole.class)
    void shouldAssignOnlyRequestedRole(RegistrationRole role) {

        RegisterRequest request = createRequest(EMAIL, role);

        mockSuccessfulRegistration();

        authService.register(request);

        User savedUser = captureSavedUser();

        assertThat(savedUser.getRoles())
                .hasSize(1)
                .containsExactly(UserRole.valueOf(role.name()))
                .doesNotContain(UserRole.ADMIN);
    }

    @Test
    void shouldConvertUniqueEmailViolationToBusinessException() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        when(userRepository.existsByEmailNormalized(EMAIL))
                .thenReturn(false);

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        ConstraintViolationException constraintViolation =
                mock(ConstraintViolationException.class);

        when(constraintViolation.getConstraintName())
                .thenReturn("uk_users_email_normalized");

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException(
                        "Duplicate email",
                        constraintViolation
                );

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(databaseException);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.register(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);

        verify(userRepository).saveAndFlush(any(User.class));
    }

    @Test
    void shouldRethrowOtherConstraintViolations() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        when(userRepository.existsByEmailNormalized(EMAIL))
                .thenReturn(false);

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        ConstraintViolationException constraintViolation =
                mock(ConstraintViolationException.class);

        when(constraintViolation.getConstraintName())
                .thenReturn("chk_users_status");

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException(
                        "Invalid user status",
                        constraintViolation
                );

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(databaseException);

        assertThatThrownBy(() -> authService.register(request))
                .isSameAs(databaseException);
    }

    @Test
    void shouldRethrowDatabaseExceptionWithoutConstraint() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        when(userRepository.existsByEmailNormalized(EMAIL))
                .thenReturn(false);

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException(
                        "Unexpected database error"
                );

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(databaseException);

        assertThatThrownBy(() -> authService.register(request))
                .isSameAs(databaseException);
    }

    @Test
    void shouldNotSaveUserWhenPasswordEncodingFails() {

        RegisterRequest request = createRequest(
                EMAIL,
                RegistrationRole.ATHLETE
        );

        when(userRepository.existsByEmailNormalized(EMAIL))
                .thenReturn(false);

        when(passwordEncoder.encode(PASSWORD))
                .thenThrow(new IllegalStateException(
                        "Password encoding failed"
                ));

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Password encoding failed");

        verify(userRepository, never())
                .saveAndFlush(any(User.class));
    }

    private RegisterRequest createRequest(
            String email,
            RegistrationRole role
    ) {

        return new RegisterRequest(
                email,
                PASSWORD,
                DISPLAY_NAME,
                role
        );
    }

    private void mockSuccessfulRegistration() {

        when(userRepository.existsByEmailNormalized(EMAIL))
                .thenReturn(false);

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> {

                    User user = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            user,
                            "id",
                            USER_ID
                    );

                    return user;
                });
    }

    private User captureSavedUser() {

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).saveAndFlush(userCaptor.capture());

        return userCaptor.getValue();
    }
}