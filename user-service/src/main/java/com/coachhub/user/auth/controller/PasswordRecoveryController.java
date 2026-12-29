package com.coachhub.user.auth.controller;

import com.coachhub.user.auth.dto.ForgotPasswordRequest;
import com.coachhub.user.auth.dto.ResetPasswordRequest;
import com.coachhub.user.auth.recovery.PasswordRecoveryService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class PasswordRecoveryController {

    private final PasswordRecoveryService recoveryService;

    public PasswordRecoveryController(
            PasswordRecoveryService recoveryService
    ) {
        this.recoveryService = recoveryService;
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        recoveryService.forgotPassword(request.email());

        return ResponseEntity.accepted()
                .cacheControl(CacheControl.noStore())
                .build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        recoveryService.resetPassword(request);

        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .build();
    }
}