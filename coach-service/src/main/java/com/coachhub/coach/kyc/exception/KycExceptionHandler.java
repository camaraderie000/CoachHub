package com.coachhub.coach.kyc.exception;

import com.coachhub.coach.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.net.URI;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class KycExceptionHandler {

    @ExceptionHandler(KycException.class)
    public ResponseEntity<ProblemDetail> handleKycException(
            KycException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                exception.getErrorCode(),
                request
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> handleMaxUploadSize(
            MaxUploadSizeExceededException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                KycErrorCode.KYC_FILE_TOO_LARGE,
                request
        );
    }

    @ExceptionHandler({
            MissingServletRequestPartException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ProblemDetail> handleMissingParameter(
            Exception exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                KycErrorCode.KYC_INVALID_REQUEST,
                request
        );
    }

    private ResponseEntity<ProblemDetail> buildResponse(
            KycErrorCode errorCode,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                errorCode.getStatus(),
                errorCode.getMessage()
        );

        problem.setTitle(
                errorCode.getStatus().getReasonPhrase()
        );

        problem.setInstance(
                URI.create(request.getRequestURI())
        );

        problem.setProperty(
                "code",
                errorCode.name()
        );

        problem.setProperty(
                "requestId",
                request.getAttribute(RequestIdFilter.ATTRIBUTE_NAME)
        );

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(problem);
    }
}