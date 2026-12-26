package com.coachhub.user.auth.dto;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegisterRequestTest {

    private static final String VALID_EMAIL = "ivan@example.com";

    private static final String VALID_PASSWORD = "StrongPassword123!";

    private static final String VALID_NAME = "Иван Петров";

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @ParameterizedTest
    @EnumSource(RegistrationRole.class)
    void shouldAcceptValidRegistration(RegistrationRole role) {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                VALID_PASSWORD,
                VALID_NAME,
                role
        );
        Set<ConstraintViolation<RegisterRequest>> violations =
                validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "incorrect-email",
            "ivan@",
            "@example.com"
    })
    void shouldRejectInvalidEmail(String email) {
        RegisterRequest request = new RegisterRequest(
                email,
                VALID_PASSWORD,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );
        assertInvalidField(request, "email");
    }

    @Test
    void shouldRejectTooLongEmail() {
        RegisterRequest request = new RegisterRequest(
                "a".repeat(255) + "@example.com",
                VALID_PASSWORD,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );
        assertInvalidField(request, "email");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "12345",
            "12345678901",
            "            "
    })
    void shouldRejectInvalidPassword(String password) {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                password,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );
        assertInvalidField(request, "password");
    }

    @Test
    void shouldAcceptPasswordWithExactlyTwelveCharacters() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                "Abcdef12345!",
                VALID_NAME,
                RegistrationRole.ATHLETE
        );
        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "    ",
            "A"
    })
    void shouldRejectInvalidDisplayName(String displayName) {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                VALID_PASSWORD,
                displayName,
                RegistrationRole.ATHLETE
        );
        assertInvalidField(request, "displayName");
    }

    @Test
    void shouldRejectTooLongDisplayName() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                VALID_PASSWORD,
                "a".repeat(101),
                RegistrationRole.ATHLETE
        );
        assertInvalidField(request, "displayName");
    }

    @Test
    void shouldRejectMissingRole() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                VALID_PASSWORD,
                VALID_NAME,
                null
        );
        assertInvalidField(request, "role");
    }

    @Test
    void shouldRejectAdminRoleDuringDeserialization() {
        String json = """
                {
                  "email": "ivan@example.com",
                  "password": "StrongPassword123!",
                  "displayName": "Иван Петров",
                  "role": "ADMIN"
                }
                """;
        assertThatThrownBy(() ->
                objectMapper.readValue(json, RegisterRequest.class)
        ).isInstanceOf(InvalidFormatException.class);
    }

    @Test
    void shouldDeserializeValidRegistration()
            throws JsonProcessingException {
        String json = """
                {
                  "email": "ivan@example.com",
                  "password": "StrongPassword123!",
                  "displayName": "Иван Петров",
                  "role": "ATHLETE"
                }
                """;
        RegisterRequest request = objectMapper.readValue(
                json,
                RegisterRequest.class
        );
        assertThat(request.email()).isEqualTo(VALID_EMAIL);
        assertThat(request.password()).isEqualTo(VALID_PASSWORD);
        assertThat(request.displayName()).isEqualTo(VALID_NAME);
        assertThat(request.role()).isEqualTo(RegistrationRole.ATHLETE);
    }

    @Test
    void shouldNotSerializePassword()
            throws JsonProcessingException {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                VALID_PASSWORD,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );

        String json = objectMapper.writeValueAsString(request);

        assertThat(json)
                .doesNotContain("password")
                .doesNotContain(VALID_PASSWORD);
    }

    @Test
    void shouldNotExposeSensitiveDataInToString() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                VALID_PASSWORD,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );
        assertThat(request.toString())
                .doesNotContain(VALID_PASSWORD)
                .doesNotContain(VALID_EMAIL)
                .doesNotContain(VALID_NAME);
    }

    private void assertInvalidField(
            RegisterRequest request,
            String fieldName
    ) {
        Set<ConstraintViolation<RegisterRequest>> violations =
                validator.validate(request);
        assertThat(violations)
                .extracting(violation ->
                        violation.getPropertyPath().toString())
                .contains(fieldName);
    }

    @Test
    void shouldTrimEmailAndDisplayName() {

        RegisterRequest request = new RegisterRequest(
                "  ivan@example.com  ",
                VALID_PASSWORD,
                "  Иван Петров  ",
                RegistrationRole.ATHLETE
        );

        assertThat(request.email())
                .isEqualTo("ivan@example.com");

        assertThat(request.displayName())
                .isEqualTo("Иван Петров");
    }

    @Test
    void shouldNotTrimPassword() {

        String password = "  StrongPassword123!  ";

        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                password,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );

        assertThat(request.password()).isEqualTo(password);
    }

    @Test
    void shouldAcceptPasswordWithExactly72Bytes() {

        String password = "a".repeat(72);

        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                password,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectPasswordLongerThan72Bytes() {

        String password = "я".repeat(40);

        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                password,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );

        assertInvalidField(request, "passwordLengthValid");
    }

    @Test
    void shouldAcceptCyrillicPasswordWithExactly72Bytes() {

        String password = "я".repeat(36);

        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                password,
                VALID_NAME,
                RegistrationRole.ATHLETE
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectDisplayNameWithOnlySpaces() {

        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                VALID_PASSWORD,
                "       ",
                RegistrationRole.ATHLETE
        );

        assertInvalidField(request, "displayName");
    }

    @Test
    void shouldRejectDisplayNameWithOneCharacterAfterTrimming() {

        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL,
                VALID_PASSWORD,
                "   A   ",
                RegistrationRole.ATHLETE
        );

        assertInvalidField(request, "displayName");
    }
}