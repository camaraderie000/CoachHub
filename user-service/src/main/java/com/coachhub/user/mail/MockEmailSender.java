package com.coachhub.user.mail;

import com.coachhub.user.config.EmailVerificationProperties;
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

    private final Map<String, MailMessage> messages =
            new LinkedHashMap<>();

    private final Clock clock;
    private final EmailVerificationProperties properties;

    public MockEmailSender(
            Clock clock,
            EmailVerificationProperties properties
    ) {
        this.clock = clock;
        this.properties = properties;
    }

    @Override
    public synchronized void sendVerificationCode(
            String email,
            String code
    ) {
        removeExpiredMessages();

        String normalizedEmail = normalizeEmail(email);

        Instant expiresAt = clock.instant()
                .plusSeconds(properties.codeTtlSeconds());

        messages.remove(normalizedEmail);
        if (messages.size() >= MAX_MESSAGES) {
            messages.remove(messages.keySet().iterator().next());
        }
        messages.put(
                normalizedEmail,
                new MailMessage(code, expiresAt)
        );
    }

    public synchronized Optional<String> getVerificationCode(
            String email
    ) {
        removeExpiredMessages();
        MailMessage message = messages.get(normalizeEmail(email));
        if (message == null) {
            return Optional.empty();
        }
        return Optional.of(message.code());
    }

    private void removeExpiredMessages() {

        Instant now = clock.instant();

        messages.values().removeIf(
                message -> !message.expiresAt().isAfter(now)
        );
    }
    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private record MailMessage(
            String code,
            Instant expiresAt
    ) {
        @Override
        public String toString() {
            return "MailMessage[code=REDACTED]";
        }
    }
}