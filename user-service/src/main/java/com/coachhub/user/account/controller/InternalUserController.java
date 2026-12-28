package com.coachhub.user.account.controller;

import com.coachhub.user.account.dto.PublicUserResponse;
import com.coachhub.user.account.dto.UserStatusResponse;
import com.coachhub.user.account.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/v1/accounts")
public class InternalUserController {

    private final UserService userService;

    public InternalUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{userId}/status")
    public UserStatusResponse getAccountStatus(
            @PathVariable("userId") UUID userId
    ) {
        return userService.getAccountStatus(userId);
    }

    @GetMapping("/{userId}/public")
    public PublicUserResponse getPublicUser(
            @PathVariable("userId") UUID userId
    ) {
        return userService.getPublicUser(userId);
    }
}