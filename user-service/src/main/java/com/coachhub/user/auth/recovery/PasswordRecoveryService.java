package com.coachhub.user.auth.recovery;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.dto.ResetPasswordRequest;
import com.coachhub.user.auth.limit.LoginRateLimiter;
import com.coachhub.user.auth.session.RefreshSessionRepository;
import com.coachhub.user.auth.session.RefreshSessionStatus;
import com.coachhub.user.auth.verification.VerificationCodeGenerator;
import com.coachhub.user.auth.verification.VerificationCodeHasher;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import com.coachhub.user.mail.EmailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.Locale;
import java.util.UUID;

@Service
public class PasswordRecoveryService {

    private final UserRepository userRepository;

    private final RefreshSessionRepository sessionRepository;

    private final VerificationCodeGenerator codeGenerator;

    private final VerificationCodeHasher codeHasher;

    private final PasswordResetCodeStore codeStore;

    private final EmailSender emailSender;

    private final PasswordEncoder passwordEncoder;

    private final TransactionTemplate transactionTemplate;

    private final LoginRateLimiter loginRateLimiter;

    private final Clock clock;

    public PasswordRecoveryService(
            UserRepository userRepository,
            RefreshSessionRepository sessionRepository,
            VerificationCodeGenerator codeGenerator,
            VerificationCodeHasher codeHasher,
            PasswordResetCodeStore codeStore,
            EmailSender emailSender,
            PasswordEncoder passwordEncoder,
            TransactionTemplate transactionTemplate,
            LoginRateLimiter loginRateLimiter,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.codeGenerator = codeGenerator;
        this.codeHasher = codeHasher;
        this.codeStore = codeStore;
        this.emailSender = emailSender;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = transactionTemplate;
        this.loginRateLimiter = loginRateLimiter;
        this.clock = clock;
    }

    public void forgotPassword(String email) {

        String normalizedEmail = normalizeEmail(email);

        User user = userRepository
                .findByEmailNormalized(normalizedEmail)
                .filter(account ->
                        account.getStatus() == UserStatus.ACTIVE
                )
                .orElse(null);

        String emailHash =
                codeHasher.hashEmail(normalizedEmail);

        String code = codeGenerator.generate();

        UUID userId = user != null
                ? user.getId()
                : UUID.randomUUID();

        String currentPasswordHash = user != null
                ? user.getPasswordHash()
                : UUID.randomUUID().toString();

        String codeHash = codeHasher.hashPasswordReset(
                userId,
                currentPasswordHash,
                code
        );

        boolean saved = codeStore.save(
                emailHash,
                codeHash
        );

        if (saved && user != null) {

            emailSender.sendPasswordResetCode(
                    user.getEmail(),
                    code
            );
        }
    }

    public void resetPassword(ResetPasswordRequest request) {

        String normalizedEmail =
                normalizeEmail(request.email());

        User account = userRepository
                .findByEmailNormalized(normalizedEmail)
                .filter(user ->
                        user.getStatus() == UserStatus.ACTIVE
                )
                .orElse(null);

        String emailHash =
                codeHasher.hashEmail(normalizedEmail);

        UUID userId = account != null
                ? account.getId()
                : UUID.randomUUID();

        String previousPasswordHash = account != null
                ? account.getPasswordHash()
                : UUID.randomUUID().toString();

        String codeHash = codeHasher.hashPasswordReset(
                userId,
                previousPasswordHash,
                request.code()
        );

        codeStore.verifyAndConsume(
                emailHash,
                codeHash
        );

        if (account == null) {
            throw invalidCode();
        }

        String newPasswordHash = passwordEncoder.encode(
                request.newPassword()
        );

        transactionTemplate.executeWithoutResult(transaction -> {

            User user = userRepository
                    .findByIdForUpdate(userId)
                    .orElseThrow(this::invalidCode);

            if (user.getStatus() != UserStatus.ACTIVE) {
                throw invalidCode();
            }

            if (!user.getPasswordHash()
                    .equals(previousPasswordHash)) {

                throw invalidCode();
            }

            user.changePassword(
                    newPasswordHash,
                    clock.instant()
            );

            sessionRepository.revokeAllByUserId(
                    userId,
                    RefreshSessionStatus.ACTIVE,
                    RefreshSessionStatus.REVOKED
            );
        });

        loginRateLimiter.clear(normalizedEmail);
    }

    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private BusinessException invalidCode() {
        return new BusinessException(
                ErrorCode.INVALID_PASSWORD_RESET_CODE
        );
    }
}