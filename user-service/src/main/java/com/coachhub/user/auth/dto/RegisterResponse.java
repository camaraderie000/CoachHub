package com.coachhub.user.auth.dto;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.account.entity.UserStatus;

import java.util.Set;
import java.util.UUID;

public record RegisterResponse(
        UUID id,
        String email,
        String displayName,
        Set<UserRole> roles,
        UserStatus status
) {

    public static RegisterResponse from(User user) {

        return new RegisterResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRoles(),
                user.getStatus()
        );
    }
}