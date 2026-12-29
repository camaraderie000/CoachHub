package com.coachhub.user.auth.controller;

import com.coachhub.user.auth.dto.LoginRequest;
import com.coachhub.user.auth.dto.RefreshTokenRequest;
import com.coachhub.user.auth.dto.TokenResponse;
import com.coachhub.user.auth.service.LoginService;
import com.coachhub.user.auth.service.SessionService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class SessionController {

    private final SessionService sessionService;

    private final LoginService loginService;

    public SessionController(
            SessionService sessionService,
            LoginService loginService
    ) {
        this.sessionService = sessionService;
        this.loginService = loginService;
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        TokenResponse response = loginService.login(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        TokenResponse response = sessionService.refresh(
                request.refreshToken()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        sessionService.logout(request.refreshToken());

        return ResponseEntity.noContent().build();
    }
}