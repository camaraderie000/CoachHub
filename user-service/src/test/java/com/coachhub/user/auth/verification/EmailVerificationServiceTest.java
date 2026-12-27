package com.coachhub.user.auth.verification;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.dto.VerifyEmailRequest;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import com.coachhub.user.mail.EmailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    private static final UUID USER_ID = UUID.fromString(
            "85de7d37-3a19-456b-9f4f-fae2e6a3b744"
    );

    private static final String EMAIL = "ivan@example.com";

    private static final String CODE = "482915";

    private static final String HASH = "verification-code-hash";

    private static final Instant NOW =
            Instant.parse("2026-12-27T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private VerificationCodeGenerator codeGenerator;

    @Mock
    private VerificationCodeHasher codeHasher;

    @Mock
    private VerificationCodeStore codeStore;

    @Mock
    private EmailSender emailSender;

    @Mock
    private User user;

    private EmailVerificationService emailVerificationService;

    @BeforeEach
    void setUp() {

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

        emailVerificationService = new EmailVerificationService(
                userRepository,
                codeGenerator,
                codeHasher,
                codeStore,
                emailSender,
                clock
        );
    }

    // Send verification code

    @Test
    void shouldGenerateAndSendVerificationCode() {

        when(codeGenerator.generate()).thenReturn(CODE);

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        emailVerificationService.sendCode(USER_ID, EMAIL);

        verify(codeGenerator).generate();

        verify(codeHasher).hash(USER_ID, CODE);

        verify(codeStore).save(USER_ID, HASH);

        verify(emailSender).sendVerificationCode(EMAIL, CODE);
    }

    @Test
    void shouldNotSendEmailWhenRedisIsUnavailable() {

        when(codeGenerator.generate()).thenReturn(CODE);

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        doThrow(new BusinessException(
                ErrorCode.EMAIL_VERIFICATION_UNAVAILABLE
        )).when(codeStore).save(USER_ID, HASH);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.sendCode(USER_ID, EMAIL)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_VERIFICATION_UNAVAILABLE);

        verifyNoInteractions(emailSender);
    }

    @Test
    void shouldNotSendCodeDuringCooldown() {

        when(codeGenerator.generate()).thenReturn(CODE);

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        doThrow(new BusinessException(
                ErrorCode.VERIFICATION_CODE_RATE_LIMIT
        )).when(codeStore).save(USER_ID, HASH);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.sendCode(USER_ID, EMAIL)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.VERIFICATION_CODE_RATE_LIMIT);

        verifyNoInteractions(emailSender);
    }

    // Verify email

    @Test
    void shouldActivateUserWhenCodeIsValid() {

        mockPendingUser();

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        when(userRepository.updateStatusIfCurrent(
                USER_ID,
                UserStatus.PENDING_EMAIL,
                UserStatus.ACTIVE,
                NOW
        )).thenReturn(1);

        VerifyEmailRequest request =
                new VerifyEmailRequest(EMAIL, CODE);

        emailVerificationService.verifyEmail(request);

        verify(codeStore).verifyAndConsume(USER_ID, HASH);

        verify(userRepository).updateStatusIfCurrent(
                USER_ID,
                UserStatus.PENDING_EMAIL,
                UserStatus.ACTIVE,
                NOW
        );
    }

    @Test
    void shouldNormalizeEmailBeforeVerification() {

        mockPendingUser();

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        when(userRepository.updateStatusIfCurrent(
                USER_ID,
                UserStatus.PENDING_EMAIL,
                UserStatus.ACTIVE,
                NOW
        )).thenReturn(1);

        VerifyEmailRequest request =
                new VerifyEmailRequest("IVAN@EXAMPLE.COM", CODE);

        emailVerificationService.verifyEmail(request);

        verify(userRepository).findByEmailNormalized(EMAIL);

        verify(codeStore).verifyAndConsume(USER_ID, HASH);
    }

    @Test
    void shouldRejectInvalidCode() {

        mockPendingUser();

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        doThrow(new BusinessException(
                ErrorCode.INVALID_VERIFICATION_CODE
        )).when(codeStore).verifyAndConsume(USER_ID, HASH);

        VerifyEmailRequest request =
                new VerifyEmailRequest(EMAIL, CODE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyEmail(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_VERIFICATION_CODE);

        verify(userRepository, never())
                .updateStatusIfCurrent(any(), any(), any(), any());
    }

    @Test
    void shouldRejectExceededVerificationAttempts() {

        mockPendingUser();

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        doThrow(new BusinessException(
                ErrorCode.VERIFICATION_ATTEMPTS_EXCEEDED
        )).when(codeStore).verifyAndConsume(USER_ID, HASH);

        VerifyEmailRequest request =
                new VerifyEmailRequest(EMAIL, CODE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyEmail(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.VERIFICATION_ATTEMPTS_EXCEEDED);

        verify(userRepository, never())
                .updateStatusIfCurrent(any(), any(), any(), any());
    }

    @Test
    void shouldRejectAlreadyVerifiedUser() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.of(user));

        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        VerifyEmailRequest request =
                new VerifyEmailRequest(EMAIL, CODE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyEmail(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_ALREADY_VERIFIED);

        verifyNoInteractions(codeStore, codeHasher);

        verify(userRepository, never())
                .updateStatusIfCurrent(any(), any(), any(), any());
    }

    @Test
    void shouldRejectBlockedUser() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.of(user));

        when(user.getStatus()).thenReturn(UserStatus.BLOCKED);

        VerifyEmailRequest request =
                new VerifyEmailRequest(EMAIL, CODE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyEmail(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.ACCOUNT_BLOCKED);

        verifyNoInteractions(codeStore, codeHasher);

        verify(userRepository, never())
                .updateStatusIfCurrent(any(), any(), any(), any());
    }

    @Test
    void shouldRejectUnknownEmail() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.empty());

        VerifyEmailRequest request =
                new VerifyEmailRequest(EMAIL, CODE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyEmail(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_VERIFICATION_CODE);

        verifyNoInteractions(codeStore, codeHasher);
    }

    @Test
    void shouldNotActivateUserWhenStatusChangedConcurrently() {

        mockPendingUser();

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        when(userRepository.updateStatusIfCurrent(
                USER_ID,
                UserStatus.PENDING_EMAIL,
                UserStatus.ACTIVE,
                NOW
        )).thenReturn(0);

        VerifyEmailRequest request =
                new VerifyEmailRequest(EMAIL, CODE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyEmail(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.INVALID_VERIFICATION_CODE);

        verify(codeStore).verifyAndConsume(USER_ID, HASH);
    }

    @Test
    void shouldNotActivateUserWhenRedisIsUnavailable() {

        mockPendingUser();

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        doThrow(new BusinessException(
                ErrorCode.EMAIL_VERIFICATION_UNAVAILABLE
        )).when(codeStore).verifyAndConsume(USER_ID, HASH);

        VerifyEmailRequest request =
                new VerifyEmailRequest(EMAIL, CODE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyEmail(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_VERIFICATION_UNAVAILABLE);

        verify(userRepository, never())
                .updateStatusIfCurrent(any(), any(), any(), any());
    }

    // Resend verification code

    @Test
    void shouldResendCodeForPendingUser() {

        mockPendingUser();

        when(user.getEmail()).thenReturn(EMAIL);

        when(codeGenerator.generate()).thenReturn(CODE);

        when(codeHasher.hash(USER_ID, CODE)).thenReturn(HASH);

        emailVerificationService.resendCode(EMAIL);

        verify(codeGenerator).generate();

        verify(codeHasher).hash(USER_ID, CODE);

        verify(codeStore).save(USER_ID, HASH);

        verify(emailSender).sendVerificationCode(EMAIL, CODE);
    }

    @Test
    void shouldNotResendCodeForActiveUser() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.of(user));

        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        emailVerificationService.resendCode(EMAIL);

        verifyNoInteractions(
                codeGenerator,
                codeHasher,
                codeStore,
                emailSender
        );
    }

    @Test
    void shouldNotResendCodeForBlockedUser() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.of(user));

        when(user.getStatus()).thenReturn(UserStatus.BLOCKED);

        emailVerificationService.resendCode(EMAIL);

        verifyNoInteractions(
                codeGenerator,
                codeHasher,
                codeStore,
                emailSender
        );
    }

    @Test
    void shouldNotResendCodeForUnknownEmail() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.empty());

        emailVerificationService.resendCode(EMAIL);

        verifyNoInteractions(
                codeGenerator,
                codeHasher,
                codeStore,
                emailSender
        );
    }

    // Helper methods

    private void mockPendingUser() {

        when(userRepository.findByEmailNormalized(EMAIL))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(USER_ID);

        when(user.getStatus()).thenReturn(UserStatus.PENDING_EMAIL);
    }
}