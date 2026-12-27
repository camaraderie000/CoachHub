package com.coachhub.user.auth.service;

import com.coachhub.user.account.entity.User;
import com.coachhub.user.account.entity.UserStatus;
import com.coachhub.user.account.repository.UserRepository;
import com.coachhub.user.auth.dto.LoginRequest;
import com.coachhub.user.auth.dto.TokenResponse;
import com.coachhub.user.auth.session.RefreshSession;
import com.coachhub.user.auth.session.RefreshSessionRepository;
import com.coachhub.user.auth.session.RefreshSessionStatus;
import com.coachhub.user.config.JwtProperties;
import com.coachhub.user.exception.BusinessException;
import com.coachhub.user.exception.ErrorCode;
import com.coachhub.user.security.JwtService;
import com.coachhub.user.security.RefreshTokenGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class SessionService {

    private final UserRepository userRepository;
    private final RefreshSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenGenerator tokenGenerator;
    private final JwtProperties properties;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public SessionService(
            UserRepository userRepository,
            RefreshSessionRepository sessionRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenGenerator tokenGenerator,
            JwtProperties properties,
            TransactionTemplate transactionTemplate,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenGenerator = tokenGenerator;
        this.properties = properties;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public TokenResponse login(LoginRequest request) {
        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BusinessException(
                    ErrorCode.INVALID_CREDENTIALS
            );
        }

        User account = userRepository
                .findByEmailNormalized(email)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.INVALID_CREDENTIALS
                        )
                );

        if (!passwordEncoder.matches(
                request.password(),
                account.getPasswordHash()
        )) {
            throw new BusinessException(
                    ErrorCode.INVALID_CREDENTIALS
            );
        }

        return transactionTemplate.execute(transaction -> {
            User user = userRepository
                    .findByIdForUpdate(account.getId())
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.INVALID_CREDENTIALS
                            )
                    );

            if (!user.getPasswordHash()
                    .equals(account.getPasswordHash())) {

                throw new BusinessException(
                        ErrorCode.INVALID_CREDENTIALS
                );
            }

            validateAccountStatus(user);

            Instant now = clock.instant();

            return issueTokens(
                    user,
                    UUID.randomUUID(),
                    now.plus(properties.refreshTtl())
            );
        });
    }

    public TokenResponse refresh(String refreshToken) {
        String tokenHash = tokenGenerator.hash(refreshToken);

        TokenResponse response = transactionTemplate.execute(
                transaction -> rotateToken(tokenHash)
        );

        if (response == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_REFRESH_TOKEN
            );
        }

        return response;
    }

    public void logout(String refreshToken) {
        String tokenHash = tokenGenerator.hash(refreshToken);

        transactionTemplate.executeWithoutResult(transaction -> {

            UUID userId = sessionRepository
                    .findUserIdByTokenHash(tokenHash)
                    .orElse(null);

            if (userId == null) {
                return;
            }

            if (userRepository.findByIdForUpdate(userId).isEmpty()) {
                return;
            }

            sessionRepository.findByTokenHash(tokenHash)
                    .ifPresent(session ->
                            revokeFamily(session.getFamilyId())
                    );
        });
    }

    private TokenResponse rotateToken(String tokenHash) {
        UUID userId = sessionRepository
                .findUserIdByTokenHash(tokenHash)
                .orElse(null);

        if (userId == null) {
            return null;
        }

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElse(null);

        if (user == null) {
            return null;
        }

        RefreshSession session = sessionRepository
                .findByTokenHash(tokenHash)
                .orElse(null);

        if (session == null) {
            return null;
        }

        if (session.getStatus() == RefreshSessionStatus.USED) {

            revokeFamily(session.getFamilyId());

            return null;
        }

        if (!session.isActive()) {
            return null;
        }

        if (session.isExpired(clock.instant())
                || user.getStatus() != UserStatus.ACTIVE) {

            revokeFamily(session.getFamilyId());

            return null;
        }

        session.markUsed();

        sessionRepository.saveAndFlush(session);

        return issueTokens(
                user,
                session.getFamilyId(),
                session.getExpiresAt()
        );
    }

    private TokenResponse issueTokens(
            User user,
            UUID familyId,
            Instant refreshExpiresAt
    ) {
        String accessToken = jwtService.generateAccessToken(user);

        String refreshToken = tokenGenerator.generate();

        String tokenHash = tokenGenerator.hash(refreshToken);

        RefreshSession session = new RefreshSession(
                user.getId(),
                familyId,
                tokenHash,
                clock.instant(),
                refreshExpiresAt
        );

        sessionRepository.saveAndFlush(session);

        return new TokenResponse(
                accessToken,
                refreshToken,
                properties.accessTtl().toSeconds(),
                "Bearer"
        );
    }

    private void revokeFamily(UUID familyId) {
        sessionRepository.revokeFamily(
                familyId,
                RefreshSessionStatus.ACTIVE,
                RefreshSessionStatus.REVOKED
        );
    }

    private void validateAccountStatus(User user) {
        if (user.getStatus() == UserStatus.PENDING_EMAIL) {

            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }

        if (user.getStatus() == UserStatus.BLOCKED) {

            throw new BusinessException(
                    ErrorCode.ACCOUNT_BLOCKED
            );
        }
    }
}