package com.coachhub.user.mail;

import com.coachhub.user.config.EmailVerificationProperties;
import com.coachhub.user.config.PasswordRecoveryProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Component
@Profile({"local", "test"})
public class MockEmailSender implements EmailSender {

    private static final int MAX_MESSAGES = 1000;
    private static final int NOTIFICATION_TTL_SECONDS = 86400;
    private static final String COACH_VERIFIED_MESSAGE =
            "Ваша заявка на верификацию тренера одобрена. "
                    + "Теперь вы можете работать как проверенный тренер.";

    private final Map<String, MailMessage> messages = new LinkedHashMap<>();
    private final Clock clock;
    private final EmailVerificationProperties verificationProperties;
    private final PasswordRecoveryProperties recoveryProperties;

    public MockEmailSender(
            Clock clock,
            EmailVerificationProperties verificationProperties,
            PasswordRecoveryProperties recoveryProperties
    ) {
        this.clock = clock;
        this.verificationProperties = verificationProperties;
        this.recoveryProperties = recoveryProperties;
    }

    @Override
    public synchronized void sendVerificationCode(String email, String code) {
        saveMessage(verificationKey(email), code, verificationProperties.codeTtlSeconds());
    }

    @Override
    public synchronized void sendPasswordResetCode(String email, String code) {
        saveMessage(passwordResetKey(email), code, recoveryProperties.codeTtlSeconds());
    }

    @Override
    public synchronized void sendCoachVerifiedNotification(String email) {
        saveMessage(coachVerifiedKey(email), COACH_VERIFIED_MESSAGE, NOTIFICATION_TTL_SECONDS);
    }

    public synchronized Optional<String> getVerificationCode(String email) {
        return getMessage(verificationKey(email));
    }

    public synchronized Optional<String> getPasswordResetCode(String email) {
        return getMessage(passwordResetKey(email));
    }

    public synchronized Optional<String> getCoachVerifiedNotification(String email) {
        return getMessage(coachVerifiedKey(email));
    }

    private void saveMessage(String key, String content, int ttlSeconds) {
        removeExpiredMessages();
        Instant expiresAt = clock.instant().plusSeconds(ttlSeconds);
        messages.remove(key);
        if (messages.size() >= MAX_MESSAGES) {
            messages.remove(messages.keySet().iterator().next());
        }
        messages.put(key, new MailMessage(content, expiresAt));
    }

    private Optional<String> getMessage(String key) {
        removeExpiredMessages();
        return Optional.ofNullable(messages.get(key)).map(MailMessage::content);
    }

    private void removeExpiredMessages() {
        Instant now = clock.instant();
        messages.values().removeIf(message -> !message.expiresAt().isAfter(now));
    }

    private String verificationKey(String email) {
        return "verification:" + normalizeEmail(email);
    }

    private String passwordResetKey(String email) {
        return "password-reset:" + normalizeEmail(email);
    }

    private String coachVerifiedKey(String email) {
        return "coach-verified:" + normalizeEmail(email);
    }

    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private record MailMessage(String content, Instant expiresAt) {
        @Override
        public String toString() {
            return "MailMessage[REDACTED]";
        }
    }
}
