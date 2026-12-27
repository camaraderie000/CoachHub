package com.coachhub.user.account.service;

import com.coachhub.user.account.dto.UserResponse;
import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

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

        return UserResponse.from(user);
    }
}