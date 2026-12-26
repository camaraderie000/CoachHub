package com.coachhub.user.auth.verification;

import com.coachhub.user.config.EmailVerificationProperties;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class VerificationCodeStore {
    private static final String CODE_PREFIX =
            "user:email-verification:";

    private static final String COOLDOWN_PREFIX =
            "user:email-verification:cooldown:";

    private static final DefaultRedisScript<Long> SAVE_CODE_SCRIPT =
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

                    redis.call('SET', KEYS[2], '1', 'EX', ARGV[3])

                    return 1
                    """,
                    Long.class
            );

    private static final DefaultRedisScript<Long> VERIFY_CODE_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local storedHash = redis.call(
                        'HGET', KEYS[1], 'hash'
                    )

                    if not storedHash then
                        return 0
                    end

                    local attempts = tonumber(
                        redis.call('HGET', KEYS[1], 'attempts')
                    )

                    local maxAttempts = tonumber(ARGV[2])

                    if attempts >= maxAttempts then
                        return -1
                    end

                    if storedHash == ARGV[1] then
                        redis.call('DEL', KEYS[1])
                        redis.call('DEL', KEYS[2])
                        return 1
                    end

                    local updatedAttempts = redis.call(
                        'HINCRBY', KEYS[1], 'attempts', 1
                    )

                    if updatedAttempts >= maxAttempts then
                        return -1
                    end

                    return 0
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;

    private final EmailVerificationProperties properties;

    public VerificationCodeStore(
            StringRedisTemplate redisTemplate,
            EmailVerificationProperties properties
    ) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    public void save(UUID userId, String codeHash) {
        try {
            Long result = redisTemplate.execute(
                    SAVE_CODE_SCRIPT,
                    List.of(
                            codeKey(userId),
                            cooldownKey(userId)
                    ),
                    codeHash,
                    String.valueOf(properties.codeTtlSeconds()),
                    String.valueOf(properties.resendCooldownSeconds())
            );

            if (result == null) {
                throw new BusinessException(
                        ErrorCode.EMAIL_VERIFICATION_UNAVAILABLE
                );
            }

            if (result == 0L) {
                throw new BusinessException(
                        ErrorCode.VERIFICATION_CODE_RATE_LIMIT
                );
            }

        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ErrorCode.EMAIL_VERIFICATION_UNAVAILABLE
            );
        }
    }

    public void verifyAndConsume(UUID userId, String codeHash) {
        try {
            Long result = redisTemplate.execute(
                    VERIFY_CODE_SCRIPT,
                    List.of(
                            codeKey(userId),
                            cooldownKey(userId)
                    ),
                    codeHash,
                    String.valueOf(properties.maxAttempts())
            );

            if (result == null) {
                throw new BusinessException(
                        ErrorCode.EMAIL_VERIFICATION_UNAVAILABLE
                );
            }

            if (result == -1L) {
                throw new BusinessException(
                        ErrorCode.VERIFICATION_ATTEMPTS_EXCEEDED
                );
            }

            if (result != 1L) {
                throw new BusinessException(
                        ErrorCode.INVALID_VERIFICATION_CODE
                );
            }
        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ErrorCode.EMAIL_VERIFICATION_UNAVAILABLE
            );
        }
    }

    private String codeKey(UUID userId) {
        return CODE_PREFIX + userId;
    }

    private String cooldownKey(UUID userId) {
        return COOLDOWN_PREFIX + userId;
    }
}