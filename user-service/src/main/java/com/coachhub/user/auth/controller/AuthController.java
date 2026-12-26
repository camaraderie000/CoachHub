package com.coachhub.user.auth.controller;

import com.coachhub.user.auth.dto.RegisterRequest;
import com.coachhub.user.auth.dto.RegisterResponse;
import com.coachhub.user.auth.dto.ResendCodeRequest;
import com.coachhub.user.auth.dto.VerifyEmailRequest;
import com.coachhub.user.auth.service.AuthService;
import com.coachhub.user.auth.verification.EmailVerificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    private final EmailVerificationService emailVerificationService;

    public AuthController(
            AuthService authService,
            EmailVerificationService emailVerificationService
    ) {
        this.authService = authService;
        this.emailVerificationService = emailVerificationService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        RegisterResponse response = authService.register(request);
        emailVerificationService.sendCode(
                response.id(),
                response.email()
        );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request
    ) {
        emailVerificationService.verifyEmail(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/resend-code")
    public ResponseEntity<Void> resendCode(
            @Valid @RequestBody ResendCodeRequest request
    ) {
        emailVerificationService.resendCode(request.email());
        return ResponseEntity.noContent().build();
    }
}