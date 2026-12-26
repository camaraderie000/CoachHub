package com.coachhub.user.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessExceptionTest {

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void shouldStoreProvidedErrorCode(ErrorCode errorCode) {

        BusinessException exception =
                new BusinessException(errorCode);

        assertThat(exception.getErrorCode())
                .isEqualTo(errorCode);
    }

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void shouldUseMessageFromErrorCode(ErrorCode errorCode) {

        BusinessException exception =
                new BusinessException(errorCode);

        assertThat(exception.getMessage())
                .isEqualTo(errorCode.getMessage());
    }

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void shouldHaveNonEmptyErrorMessage(ErrorCode errorCode) {

        assertThat(errorCode.getMessage())
                .isNotNull()
                .isNotBlank();
    }

    @Test
    void shouldReturnConflictForExistingEmail() {

        ErrorCode errorCode = ErrorCode.EMAIL_ALREADY_EXISTS;

        assertThat(errorCode.getStatus())
                .isEqualTo(HttpStatus.CONFLICT);

        assertThat(errorCode.getStatus().value())
                .isEqualTo(409);

        assertThat(errorCode.getMessage())
                .isEqualTo("Пользователь с таким email уже существует");
    }
}