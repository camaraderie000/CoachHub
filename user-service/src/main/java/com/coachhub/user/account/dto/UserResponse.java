package com.coachhub.user.account.dto;

import com.coachhub.user.account.entity.AthleteProfile;
import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.account.entity.UserStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserResponse(

        UUID id,

        String email,

        String displayName,

        Set<UserRole> roles,

        UserStatus status,

        String city,

        String goals,

        Instant createdAt

) {

    public static UserResponse from(User user) {
        return from(user, null);
    }

    public static UserResponse from(
            User user,
            AthleteProfile profile
    ) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRoles(),
                user.getStatus(),
                profile != null ? profile.getCity() : null,
                profile != null ? profile.getGoals() : null,
                user.getCreatedAt()
        );
    }
}