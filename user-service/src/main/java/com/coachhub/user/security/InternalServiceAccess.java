package com.coachhub.user.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalServiceAccess {

    private final String gatewaySecret;

    private final String coachSecret;

    public InternalServiceAccess(
            @Value("${GATEWAY_USER_SECRET:}")
            String gatewaySecret,

            @Value("${COACH_USER_SECRET:}")
            String coachSecret
    ) {
        this.gatewaySecret = gatewaySecret;
        this.coachSecret = coachSecret;
    }

    public AuthorizationManager<RequestAuthorizationContext> gateway() {
        return (authentication, context) ->
                new AuthorizationDecision(
                        isAllowed(
                                context.getRequest(),
                                "api-gateway",
                                gatewaySecret
                        )
                );
    }

    public AuthorizationManager<RequestAuthorizationContext> coach() {
        return (authentication, context) ->
                new AuthorizationDecision(
                        isAllowed(
                                context.getRequest(),
                                "coach-service",
                                coachSecret
                        )
                );
    }

    private boolean isAllowed(
            HttpServletRequest request,
            String expectedService,
            String expectedSecret
    ) {
        String service = request.getHeader("X-Service-Name");

        String secret = request.getHeader("X-Service-Secret");

        if (!expectedService.equals(service)) {
            return false;
        }

        if (expectedSecret == null || expectedSecret.isBlank()) {
            return false;
        }

        if (secret == null || secret.isBlank()) {
            return false;
        }

        if (!gatewaySecret.isBlank()
                && gatewaySecret.equals(coachSecret)) {
            return false;
        }

        return MessageDigest.isEqual(
                expectedSecret.getBytes(StandardCharsets.UTF_8),
                secret.getBytes(StandardCharsets.UTF_8)
        );
    }
}