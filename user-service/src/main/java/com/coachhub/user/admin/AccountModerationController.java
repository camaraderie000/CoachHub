package com.coachhub.user.admin;

import com.coachhub.user.web.RequestIdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AccountModerationController {

    private final AccountModerationService moderation;

    public AccountModerationController(AccountModerationService moderation) {
        this.moderation = moderation;
    }

    @PostMapping("/{userId}/block")
    public AccountModerationResult block(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID userId,
            @Valid @RequestBody Decision decision,
            @RequestAttribute(RequestIdFilter.ATTRIBUTE_NAME) String requestId
    ) {
        return moderation.change(UUID.fromString(jwt.getSubject()), userId,
                true, decision.reason().strip(), requestId);
    }

    @PostMapping("/{userId}/unblock")
    public AccountModerationResult unblock(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID userId,
            @Valid @RequestBody Decision decision,
            @RequestAttribute(RequestIdFilter.ATTRIBUTE_NAME) String requestId
    ) {
        return moderation.change(UUID.fromString(jwt.getSubject()), userId,
                false, decision.reason().strip(), requestId);
    }

    public record Decision(@NotBlank @Size(max = 500) String reason) {
        @Override
        public String toString() {
            return "Decision[REDACTED]";
        }
    }
}
