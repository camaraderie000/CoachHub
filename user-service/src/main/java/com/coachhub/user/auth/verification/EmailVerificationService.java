package com.coachhub.user.auth.verification;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.dto.VerifyEmailRequest;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import com.coachhub.user.mail.EmailSender;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Locale;
import java.util.UUID;

@Service
public class EmailVerificationService {

    private final UserRepository userRepository;
    private final VerificationCodeGenerator codeGenerator;
    private final VerificationCodeHasher codeHasher;
    private final VerificationCodeStore codeStore;
    private final EmailSender emailSender;
    private final Clock clock;

    public EmailVerificationService(
            UserRepository userRepository,
            VerificationCodeGenerator codeGenerator,
            VerificationCodeHasher codeHasher,
            VerificationCodeStore codeStore,
            EmailSender emailSender,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.codeGenerator = codeGenerator;
        this.codeHasher = codeHasher;
        this.codeStore = codeStore;
        this.emailSender = emailSender;
        this.clock = clock;
    }

    public void sendCode(UUID userId, String email) {
        String code = codeGenerator.generate();

        String codeHash = codeHasher.hash(userId, code);

        codeStore.save(userId, codeHash);

        emailSender.sendVerificationCode(email, code);
    }

    public void verifyEmail(VerifyEmailRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        User user = userRepository
                .findByEmailNormalized(normalizedEmail)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.INVALID_VERIFICATION_CODE
                        )
                );

        validatePendingStatus(user);

        String codeHash = codeHasher.hash(
                user.getId(),
                request.code()
        );

        codeStore.verifyAndConsume(user.getId(), codeHash);

        int updatedRows = userRepository.updateStatusIfCurrent(
                user.getId(),
                UserStatus.PENDING_EMAIL,
                UserStatus.ACTIVE,
                clock.instant()
        );

        if (updatedRows != 1) {
            throw new BusinessException(
                    ErrorCode.INVALID_VERIFICATION_CODE
            );
        }
    }

    public void resendCode(String email) {
        String normalizedEmail = normalizeEmail(email);

        userRepository.findByEmailNormalized(normalizedEmail)
                .filter(user ->
                        user.getStatus() == UserStatus.PENDING_EMAIL
                )
                .ifPresent(user ->
                        sendCode(user.getId(), user.getEmail())
                );
    }

    private void validatePendingStatus(User user) {
        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.EMAIL_ALREADY_VERIFIED
            );
        }
        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_BLOCKED
            );
        }
    }

    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}