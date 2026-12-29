package com.coachhub.user.auth.recovery;

import com.coachhub.user.config.PasswordRecoveryProperties;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PasswordResetCodeStore {

    private static final String CODE_PREFIX =
            "user:password-reset:code:";

    private static final String COOLDOWN_PREFIX =
            "user:password-reset:cooldown:";

    private static final DefaultRedisScript<Long> SAVE_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    if redis.call('EXISTS', KEYS[2]) == 1 then
                        return 0
                    end

                    redis.call(
                        'HSET',
                        KEYS[1],
                        'hash', ARGV[1],
                        'attempts', '0'
                    )

                    redis.call('EXPIRE', KEYS[1], ARGV[2])

                    redis.call(
                        'SET',
                        KEYS[2],
                        '1',
                        'EX',
                        ARGV[3]
                    )

                    return 1
                    """,
                    Long.class
            );

    private static final DefaultRedisScript<Long> VERIFY_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local storedHash = redis.call(
                        'HGET',
                        KEYS[1],
                        'hash'
                    )

                    if not storedHash then
                        return 0
                    end

                    local attempts = tonumber(
                        redis.call(
                            'HGET',
                            KEYS[1],
                            'attempts'
                        )
                    )

                    local maxAttempts = tonumber(ARGV[2])

                    if attempts >= maxAttempts then
                        return -1
                    end

                    if storedHash == ARGV[1] then
                        redis.call('DEL', KEYS[1])
                        return 1
                    end

                    local updatedAttempts = redis.call(
                        'HINCRBY',
                        KEYS[1],
                        'attempts',
                        1
                    )

                    if updatedAttempts >= maxAttempts then
                        return -1
                    end

                    return 0
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;

    private final PasswordRecoveryProperties properties;

    public PasswordResetCodeStore(
            StringRedisTemplate redisTemplate,
            PasswordRecoveryProperties properties
    ) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    public boolean save(
            String emailHash,
            String codeHash
    ) {
        try {

            Long result = redisTemplate.execute(
                    SAVE_SCRIPT,
                    List.of(
                            CODE_PREFIX + emailHash,
                            COOLDOWN_PREFIX + emailHash
                    ),
                    codeHash,
                    String.valueOf(properties.codeTtlSeconds()),
                    String.valueOf(properties.resendCooldownSeconds())
            );

            if (result == null) {
                throw unavailable();
            }

            return result == 1L;

        } catch (DataAccessException exception) {
            throw unavailable();
        }
    }

    public void verifyAndConsume(
            String emailHash,
            String codeHash
    ) {
        try {

            Long result = redisTemplate.execute(
                    VERIFY_SCRIPT,
                    List.of(CODE_PREFIX + emailHash),
                    codeHash,
                    String.valueOf(properties.maxAttempts())
            );

            if (result == null) {
                throw unavailable();
            }

            if (result == -1L) {
                throw new BusinessException(
                        ErrorCode.PASSWORD_RESET_ATTEMPTS_EXCEEDED
                );
            }

            if (result != 1L) {
                throw new BusinessException(
                        ErrorCode.INVALID_PASSWORD_RESET_CODE
                );
            }

        } catch (DataAccessException exception) {
            throw unavailable();
        }
    }

    private BusinessException unavailable() {
        return new BusinessException(
                ErrorCode.AUTH_STORAGE_UNAVAILABLE
        );
    }
}