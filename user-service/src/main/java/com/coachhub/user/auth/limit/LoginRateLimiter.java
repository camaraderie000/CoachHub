package com.coachhub.user.auth.limit;

import com.coachhub.user.auth.verification.VerificationCodeHasher;
import com.coachhub.user.config.PasswordRecoveryProperties;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
public class LoginRateLimiter {

    private static final String KEY_PREFIX =
            "user:login-attempts:";

    private static final DefaultRedisScript<Long> RESERVE_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local time = redis.call('TIME')

                    local now =
                        tonumber(time[1]) * 1000
                        + math.floor(tonumber(time[2]) / 1000)

                    local window = tonumber(ARGV[1])
                    local maxAttempts = tonumber(ARGV[2])
                    local attemptId = ARGV[3]

                    redis.call(
                        'ZREMRANGEBYSCORE',
                        KEYS[1],
                        '-inf',
                        now - window
                    )

                    local count = redis.call(
                        'ZCARD',
                        KEYS[1]
                    )

                    if count >= maxAttempts then
                        return 0
                    end

                    redis.call(
                        'ZADD',
                        KEYS[1],
                        now,
                        attemptId
                    )

                    redis.call(
                        'PEXPIRE',
                        KEYS[1],
                        window
                    )

                    return 1
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;

    private final VerificationCodeHasher codeHasher;

    private final PasswordRecoveryProperties properties;

    public LoginRateLimiter(
            StringRedisTemplate redisTemplate,
            VerificationCodeHasher codeHasher,
            PasswordRecoveryProperties properties
    ) {
        this.redisTemplate = redisTemplate;
        this.codeHasher = codeHasher;
        this.properties = properties;
    }

    public Attempt reserve(String email) {

        String key = buildKey(email);

        String attemptId = UUID.randomUUID().toString();

        long windowMillis =
                properties.loginWindowSeconds() * 1000L;

        try {

            Long result = redisTemplate.execute(
                    RESERVE_SCRIPT,
                    List.of(key),
                    String.valueOf(windowMillis),
                    String.valueOf(properties.loginMaxAttempts()),
                    attemptId
            );

            if (result == null) {
                throw unavailable();
            }

            if (result == 0L) {
                throw new BusinessException(
                        ErrorCode.LOGIN_RATE_LIMIT_EXCEEDED
                );
            }

            return new Attempt(key, attemptId);

        } catch (DataAccessException exception) {
            throw unavailable();
        }
    }

    public void release(Attempt attempt) {

        try {

            redisTemplate.opsForZSet().remove(
                    attempt.key(),
                    attempt.id()
            );

        } catch (DataAccessException ignored) {
            // The reservation expires automatically.
        }
    }

    public void clear(String email) {

        try {

            redisTemplate.delete(buildKey(email));

        } catch (DataAccessException ignored) {
            // The login window expires automatically.
        }
    }

    private String buildKey(String email) {

        String normalizedEmail = email.strip()
                .toLowerCase(Locale.ROOT);

        return KEY_PREFIX
                + codeHasher.hashEmail(normalizedEmail);
    }

    private BusinessException unavailable() {
        return new BusinessException(
                ErrorCode.AUTH_STORAGE_UNAVAILABLE
        );
    }

    public record Attempt(
            String key,
            String id
    ) {
    }
}