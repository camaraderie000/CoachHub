package com.coachhub.user.auth.verification;

import com.coachhub.user.TestcontainersConfiguration;
import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import com.coachhub.user.mail.MockEmailSender;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class EmailVerificationIntegrationTest {

    private static final String REGISTER_URL =
            "/api/v1/auth/register";

    private static final String VERIFY_URL =
            "/api/v1/auth/verify-email";

    private static final String RESEND_URL =
            "/api/v1/auth/resend-code";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MockEmailSender emailSender;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private VerificationCodeStore codeStore;

    @Autowired
    private VerificationCodeHasher codeHasher;

    private String email;

    @BeforeEach
    void setUp() {
        email = UUID.randomUUID() + "@example.com";
    }

    @Test
    void shouldSendCodeAfterRegistration() throws Exception {

        register();

        String code = getCode();

        assertThat(code).matches("[0-9]{6}");

        User user = getUser();

        assertThat(user.getStatus())
                .isEqualTo(UserStatus.PENDING_EMAIL);

        assertThat(redisTemplate.hasKey(codeKey(user)))
                .isTrue();
    }

    @Test
    void shouldStoreHashInsteadOfRawCode() throws Exception {

        register();

        User user = getUser();

        String code = getCode();

        Object storedHash = redisTemplate.opsForHash()
                .get(codeKey(user), "hash");

        assertThat(storedHash)
                .isEqualTo(codeHasher.hash(user.getId(), code))
                .isNotEqualTo(code);
    }

    @Test
    void shouldSetVerificationCodeTtl() throws Exception {

        register();

        Long ttl = redisTemplate.getExpire(codeKey(getUser()));

        assertThat(ttl).isBetween(1L, 300L);
    }

    @Test
    void shouldActivateAccount() throws Exception {

        register();

        User user = getUser();

        verifyCode(getCode())
                .andExpect(status().isNoContent());

        assertThat(getUser().getStatus())
                .isEqualTo(UserStatus.ACTIVE);

        assertThat(redisTemplate.hasKey(codeKey(user)))
                .isFalse();
    }

    @Test
    void shouldRejectRepeatedVerification() throws Exception {

        register();

        String code = getCode();

        verifyCode(code)
                .andExpect(status().isNoContent());

        verifyCode(code)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("EMAIL_ALREADY_VERIFIED"));
    }

    @Test
    void shouldRejectIncorrectCode() throws Exception {

        register();

        verifyCode(getIncorrectCode())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_VERIFICATION_CODE"));

        assertThat(getUser().getStatus())
                .isEqualTo(UserStatus.PENDING_EMAIL);

        Object attempts = redisTemplate.opsForHash()
                .get(codeKey(getUser()), "attempts");

        assertThat(attempts).isEqualTo("1");
    }

    @Test
    void shouldRejectExpiredCode() throws Exception {

        register();

        String code = getCode();

        String key = codeKey(getUser());

        redisTemplate.expire(key, Duration.ZERO);

        assertThat(redisTemplate.hasKey(key)).isFalse();

        verifyCode(code)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_VERIFICATION_CODE"));

        assertThat(getUser().getStatus())
                .isEqualTo(UserStatus.PENDING_EMAIL);
    }

    @Test
    void shouldLimitVerificationAttempts() throws Exception {

        register();

        String incorrectCode = getIncorrectCode();

        for (int i = 0; i < 4; i++) {

            verifyCode(incorrectCode)
                    .andExpect(status().isBadRequest());
        }

        verifyCode(incorrectCode)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code")
                        .value("VERIFICATION_ATTEMPTS_EXCEEDED"));

        verifyCode(getCode())
                .andExpect(status().isTooManyRequests());

        assertThat(getUser().getStatus())
                .isEqualTo(UserStatus.PENDING_EMAIL);
    }

    @Test
    void shouldLimitResendRequests() throws Exception {

        register();

        resendCode()
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code")
                        .value("VERIFICATION_CODE_RATE_LIMIT"));
    }

    @Test
    void shouldAllowResendAfterCooldown() throws Exception {

        register();

        User user = getUser();

        redisTemplate.delete(cooldownKey(user));

        resendCode()
                .andExpect(status().isNoContent());

        verifyCode(getCode())
                .andExpect(status().isNoContent());

        assertThat(getUser().getStatus())
                .isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void shouldRejectInvalidCodeFormat() throws Exception {

        register();

        verifyCode("ABC123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.code").exists());
    }

    @Test
    void shouldNotExposeDevMailboxInTestProfile() throws Exception {

        mockMvc.perform(
                        get("/dev/mailbox")
                                .param("email", email)
                                .with(jwt())
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldConsumeCodeOnlyOnceConcurrently() throws Exception {

        register();

        User user = getUser();

        String hash = codeHasher.hash(
                user.getId(),
                getCode()
        );

        CountDownLatch ready = new CountDownLatch(2);

        CountDownLatch start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {

            var first = executor.submit(() ->
                    consumeCode(user.getId(), hash, ready, start)
            );

            var second = executor.submit(() ->
                    consumeCode(user.getId(), hash, ready, start)
            );

            boolean bothReady = ready.await(5, TimeUnit.SECONDS);

            start.countDown();

            assertThat(bothReady).isTrue();

            boolean firstResult = first.get(5, TimeUnit.SECONDS);

            boolean secondResult = second.get(5, TimeUnit.SECONDS);

            assertThat(List.of(firstResult, secondResult))
                    .containsExactlyInAnyOrder(true, false);
        }
    }

    private boolean consumeCode(
            UUID userId,
            String hash,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {

        ready.countDown();

        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Start timeout");
        }

        try {

            codeStore.verifyAndConsume(userId, hash);

            return true;

        } catch (BusinessException exception) {

            if (exception.getErrorCode()
                    != ErrorCode.INVALID_VERIFICATION_CODE) {

                throw exception;
            }

            return false;
        }
    }

    private void register() throws Exception {

        Map<String, String> request = Map.of(
                "email", email,
                "password", "StrongPassword123!",
                "displayName", "Иван Петров",
                "role", "ATHLETE"
        );

        mockMvc.perform(
                        post(REGISTER_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated());
    }

    private ResultActions verifyCode(String code)
            throws Exception {

        Map<String, String> request = Map.of(
                "email", email,
                "code", code
        );

        return mockMvc.perform(
                post(VERIFY_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
        );
    }

    private ResultActions resendCode() throws Exception {

        return mockMvc.perform(
                post(RESEND_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", email)
                        ))
        );
    }

    private User getUser() {

        return userRepository.findByEmailNormalized(email)
                .orElseThrow();
    }

    private String getCode() {

        return emailSender.getVerificationCode(email)
                .orElseThrow();
    }

    private String getIncorrectCode() {

        return getCode().equals("000000")
                ? "111111"
                : "000000";
    }

    private String codeKey(User user) {
        return "user:email-verification:" + user.getId();
    }

    private String cooldownKey(User user) {
        return "user:email-verification:cooldown:" + user.getId();
    }
}