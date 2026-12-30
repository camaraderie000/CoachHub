package com.coachhub.coach.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String ATTRIBUTE_NAME = "requestId";

    public static final String HEADER_NAME = "X-Request-Id";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String requestId = resolveRequestId(
                request.getHeader(HEADER_NAME)
        );

        request.setAttribute(
                ATTRIBUTE_NAME,
                requestId
        );

        response.setHeader(
                HEADER_NAME,
                requestId
        );

        MDC.put(ATTRIBUTE_NAME, requestId);

        try {

            filterChain.doFilter(request, response);

        } finally {

            MDC.remove(ATTRIBUTE_NAME);
        }
    }

    private String resolveRequestId(String value) {

        if (value != null && value.length() == 36) {

            try {

                return UUID.fromString(value).toString();

            } catch (IllegalArgumentException ignored) {
            }
        }

        return UUID.randomUUID().toString();
    }
}