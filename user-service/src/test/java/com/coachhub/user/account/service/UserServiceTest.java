package com.coachhub.user.account.service;

import com.coachhub.user.account.dto.UserResponse;
import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final UUID USER_ID = UUID.fromString(
            "85de7d37-3a19-456b-9f4f-fae2e6a3b744"
    );

    private static final String EMAIL = "ivan@example.com";

    private static final String DISPLAY_NAME = "Иван Петров";

    private static final Instant CREATED_AT =
            Instant.parse("2026-12-27T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private User user;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldReturnCurrentUser() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(USER_ID);

        when(user.getEmail()).thenReturn(EMAIL);

        when(user.getDisplayName()).thenReturn(DISPLAY_NAME);

        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        when(user.getRoles())
                .thenReturn(Set.of(UserRole.ATHLETE));

        when(user.getCreatedAt()).thenReturn(CREATED_AT);

        UserResponse response = userService.getCurrentUser(USER_ID);

        assertThat(response.id()).isEqualTo(USER_ID);
        assertThat(response.email()).isEqualTo(EMAIL);
        assertThat(response.displayName()).isEqualTo(DISPLAY_NAME);

        assertThat(response.status())
                .isEqualTo(UserStatus.ACTIVE);

        assertThat(response.roles())
                .containsExactly(UserRole.ATHLETE);

        assertThat(response.createdAt())
                .isEqualTo(CREATED_AT);

        verify(userRepository).findById(USER_ID);
    }

    @Test
    void shouldThrowExceptionWhenUserDoesNotExist() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> userService.getCurrentUser(USER_ID)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void shouldRejectBlockedUser() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getStatus())
                .thenReturn(UserStatus.BLOCKED);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> userService.getCurrentUser(USER_ID)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.ACCOUNT_BLOCKED);
    }

    @Test
    void shouldRejectUnverifiedUser() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getStatus())
                .thenReturn(UserStatus.PENDING_EMAIL);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> userService.getCurrentUser(USER_ID)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_NOT_VERIFIED);
    }
}