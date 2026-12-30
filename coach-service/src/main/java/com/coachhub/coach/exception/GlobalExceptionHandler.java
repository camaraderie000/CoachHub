package com.coachhub.coach.exception;

import com.coachhub.coach.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ProblemDetail handleBusinessException(
            BusinessException exception,
            HttpServletRequest request
    ) {
        ErrorCode error = exception.getErrorCode();

        return createProblem(
                error.getStatus(),
                error.name(),
                error.getMessage(),
                request
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = createProblem(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Некорректные данные запроса",
                request
        );

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.putIfAbsent(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        problem.setProperty("fieldErrors", errors);

        return problem;
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ProblemDetail handleInvalidRequest(
            Exception exception,
            HttpServletRequest request
    ) {
        return createProblem(
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST_BODY",
                "Некорректный формат запроса",
                request
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ProblemDetail handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception,
            HttpServletRequest request
    ) {
        return createProblem(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED_MEDIA_TYPE",
                "Неподдерживаемый формат запроса",
                request
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleConflict(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof
                    org.hibernate.exception.ConstraintViolationException violation
                    && "uk_coach_profiles_user_id".equals(
                    violation.getConstraintName()
            )) {

                ErrorCode error = ErrorCode.COACH_ALREADY_EXISTS;

                return createProblem(
                        error.getStatus(),
                        error.name(),
                        error.getMessage(),
                        request
                );
            }

            cause = cause.getCause();
        }

        ErrorCode error = ErrorCode.DATA_CONFLICT;

        return createProblem(
                error.getStatus(),
                error.name(),
                error.getMessage(),
                request
        );
    }

    @ExceptionHandler(DataAccessException.class)
    public ProblemDetail handleDatabaseError(
            DataAccessException exception,
            HttpServletRequest request
    ) {
        ErrorCode error = ErrorCode.DATABASE_UNAVAILABLE;

        return createProblem(
                error.getStatus(),
                error.name(),
                error.getMessage(),
                request
        );
    }

    private ProblemDetail createProblem(
            HttpStatus status,
            String code,
            String detail,
            HttpServletRequest request
    ) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        status,
                        detail
                );

        problem.setTitle(status.getReasonPhrase());

        problem.setInstance(
                URI.create(request.getRequestURI())
        );

        problem.setProperty("code", code);

        problem.setProperty(
                "requestId",
                request.getAttribute(
                        RequestIdFilter.ATTRIBUTE_NAME
                )
        );

        return problem;
    }
}