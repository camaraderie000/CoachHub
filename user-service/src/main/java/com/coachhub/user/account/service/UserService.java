package com.coachhub.user.account.service;

import com.coachhub.user.account.dto.PublicUserResponse;
import com.coachhub.user.account.dto.UpdateProfileRequest;
import com.coachhub.user.account.dto.UserResponse;
import com.coachhub.user.account.dto.UserStatusResponse;
import com.coachhub.user.account.entity.AthleteProfile;
import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.AthleteProfileRepository;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;

    private final AthleteProfileRepository profileRepository;

    private final Clock clock;

    public UserService(
            UserRepository userRepository,
            AthleteProfileRepository profileRepository,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {

        User user = findUser(userId);

        validateAccountStatus(user);

        return buildResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(
            UUID userId,
            UpdateProfileRequest request
    ) {
        User user = findUserForUpdate(userId);

        validateAccountStatus(user);

        if (request.hasAthleteFields()
                && !user.hasRole(UserRole.ATHLETE)) {

            throw new BusinessException(
                    ErrorCode.ATHLETE_ROLE_REQUIRED
            );
        }

        Instant now = clock.instant();

        if (request.displayName() != null) {
            user.changeDisplayName(
                    request.displayName(),
                    now
            );
        }

        AthleteProfile profile = findProfile(user);

        if (request.hasAthleteFields()) {

            if (profile == null) {
                profile = new AthleteProfile(
                        user.getId(),
                        now
                );
            }

            profile.update(
                    request.city(),
                    request.goals(),
                    now
            );

            profile = profileRepository.save(profile);
        }

        return UserResponse.from(user, profile);
    }

    @Transactional
    public UserResponse addRole(
            UUID userId,
            UserRole role
    ) {
        User user = findUserForUpdate(userId);

        validateAccountStatus(user);

        if (role != UserRole.ATHLETE
                && role != UserRole.COACH) {

            throw new BusinessException(
                    ErrorCode.ROLE_ASSIGNMENT_FORBIDDEN
            );
        }

        if (!user.hasRole(UserRole.ATHLETE)
                && !user.hasRole(UserRole.COACH)) {

            throw new BusinessException(
                    ErrorCode.ROLE_ASSIGNMENT_FORBIDDEN
            );
        }

        boolean added = user.addRole(
                role,
                clock.instant()
        );

        if (!added) {
            throw new BusinessException(
                    ErrorCode.ROLE_ALREADY_ASSIGNED
            );
        }

        return buildResponse(user);
    }

    @Transactional(readOnly = true)
    public UserStatusResponse getAccountStatus(UUID userId) {

        User user = findUser(userId);

        return new UserStatusResponse(
                user.getStatus() == UserStatus.ACTIVE
        );
    }

    @Transactional(readOnly = true)
    public PublicUserResponse getPublicUser(UUID userId) {

        User user = findUser(userId);

        return new PublicUserResponse(
                user.getId(),
                user.getDisplayName(),
                user.getStatus() == UserStatus.ACTIVE,
                user.getModerationRevision()
        );
    }

    private User findUser(UUID userId) {

        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private User findUserForUpdate(UUID userId) {

        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private void validateAccountStatus(User user) {

        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_BLOCKED
            );
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token
                && token.getToken().getSubject().equals(user.getId().toString())) {
            // Access tokens from before migration 006 belong to revision zero.
            Object value = token.getToken().getClaims().getOrDefault("accountRevision", 0L);
            if (!(value instanceof Number number) || number.longValue() != user.getModerationRevision()) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED);
            }
        }
    }

    private AthleteProfile findProfile(User user) {

        if (!user.hasRole(UserRole.ATHLETE)) {
            return null;
        }

        return profileRepository.findById(user.getId())
                .orElse(null);
    }

    private UserResponse buildResponse(User user) {

        return UserResponse.from(
                user,
                findProfile(user)
        );
    }
}
