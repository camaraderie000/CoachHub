package com.coachhub.coach.security;

import com.coachhub.coach.exception.ErrorCode;
import com.coachhub.coach.web.RequestIdFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

@Component
public class SecurityErrorHandler
        implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public SecurityErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        response.setHeader(
                "WWW-Authenticate",
                "Bearer"
        );

        writeProblem(
                request,
                response,
                ErrorCode.UNAUTHORIZED
        );
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException {

        writeProblem(
                request,
                response,
                ErrorCode.ACCESS_DENIED
        );
    }

    private void writeProblem(
            HttpServletRequest request,
            HttpServletResponse response,
            ErrorCode error
    ) throws IOException {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        error.getStatus(),
                        error.getMessage()
                );

        problem.setTitle(
                error.getStatus().getReasonPhrase()
        );

        problem.setInstance(
                URI.create(request.getRequestURI())
        );

        problem.setProperty("code", error.name());

        problem.setProperty(
                "requestId",
                request.getAttribute(
                        RequestIdFilter.ATTRIBUTE_NAME
                )
        );

        response.setStatus(
                error.getStatus().value()
        );

        response.setContentType(
                MediaType.APPLICATION_PROBLEM_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        objectMapper.writeValue(
                response.getOutputStream(),
                problem
        );
    }
}