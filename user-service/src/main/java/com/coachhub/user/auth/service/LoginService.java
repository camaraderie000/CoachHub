package com.coachhub.user.auth.service;

import com.coachhub.user.auth.dto.LoginRequest;
import com.coachhub.user.auth.dto.TokenResponse;
import com.coachhub.user.auth.limit.LoginRateLimiter;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private final SessionService sessionService;

    private final LoginRateLimiter rateLimiter;

    public LoginService(
            SessionService sessionService,
            LoginRateLimiter rateLimiter
    ) {
        this.sessionService = sessionService;
        this.rateLimiter = rateLimiter;
    }

    public TokenResponse login(LoginRequest request) {

        LoginRateLimiter.Attempt attempt =
                rateLimiter.reserve(request.email());

        boolean invalidCredentials = false;

        try {

            return sessionService.login(request);

        } catch (BusinessException exception) {

            invalidCredentials =
                    exception.getErrorCode()
                            == ErrorCode.INVALID_CREDENTIALS;

            throw exception;

        } finally {

            if (!invalidCredentials) {
                rateLimiter.release(attempt);
            }
        }
    }
}