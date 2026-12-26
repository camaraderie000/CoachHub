package com.coachhub.user.auth.service;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserRole;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.dto.RegisterRequest;
import com.coachhub.user.auth.dto.RegisterResponse;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;

@Service
public class AuthService {

    private static final String EMAIL_UNIQUE_CONSTRAINT =
            "uk_users_email_normalized";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        String normalizedEmail = normalizeEmail(request.email());

        if (userRepository.existsByEmailNormalized(normalizedEmail)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        String passwordHash = passwordEncoder.encode(request.password());

        UserRole role = switch (request.role()) {
            case ATHLETE -> UserRole.ATHLETE;
            case COACH -> UserRole.COACH;
        };

        User user = new User(
                request.email(),
                normalizedEmail,
                passwordHash,
                request.displayName(),
                role,
                clock.instant()
        );

        try {

            User savedUser = userRepository.saveAndFlush(user);

            return RegisterResponse.from(savedUser);

        } catch (DataIntegrityViolationException exception) {

            if (isDuplicateEmail(exception)) {
                throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS);
            }

            throw exception;
        }
    }

    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private boolean isDuplicateEmail(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof ConstraintViolationException violation) {

                return EMAIL_UNIQUE_CONSTRAINT.equals(
                        violation.getConstraintName()
                );
            }

            cause = cause.getCause();
        }

        return false;
    }
}