package com.coachhub.user.account.controller;

import com.coachhub.user.account.dto.AddRoleRequest;
import com.coachhub.user.account.dto.UpdateProfileRequest;
import com.coachhub.user.account.dto.UserResponse;
import com.coachhub.user.account.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return userService.getCurrentUser(
                UUID.fromString(jwt.getSubject())
        );
    }

    @PatchMapping("/me")
    public UserResponse updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return userService.updateProfile(
                UUID.fromString(jwt.getSubject()),
                request
        );
    }

    @PostMapping("/me/roles")
    public UserResponse addRole(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AddRoleRequest request
    ) {
        return userService.addRole(
                UUID.fromString(jwt.getSubject()),
                request.role()
        );
    }
}