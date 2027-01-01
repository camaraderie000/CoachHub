package com.coachhub.coach.kyc.admin.controller;

import com.coachhub.coach.kyc.admin.dto.AdminKycResponse;
import com.coachhub.coach.kyc.admin.dto.KycDecisionRequest;
import com.coachhub.coach.kyc.admin.dto.KycQueueResponse;
import com.coachhub.coach.kyc.admin.service.AdminKycService;
import com.coachhub.coach.kyc.entity.KycStatus;
import com.coachhub.coach.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/kyc")
public class AdminKycController {

    private final AdminKycService adminKycService;

    public AdminKycController(AdminKycService adminKycService) {
        this.adminKycService = adminKycService;
    }

    @GetMapping
    public ResponseEntity<KycQueueResponse> getQueue(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "PENDING") KycStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return noStore(adminKycService.getQueue(UUID.fromString(jwt.getSubject()), status, page, size));
    }

    @GetMapping("/{applicationId}")
    public ResponseEntity<AdminKycResponse> getApplication(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId
    ) {
        return noStore(adminKycService.getApplication(UUID.fromString(jwt.getSubject()), applicationId));
    }

    @PostMapping("/{applicationId}/claim")
    public ResponseEntity<AdminKycResponse> claim(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId
    ) {
        return noStore(adminKycService.claim(UUID.fromString(jwt.getSubject()), applicationId));
    }

    @PostMapping("/{applicationId}/decision")
    public ResponseEntity<AdminKycResponse> decide(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID applicationId,
            @Valid @RequestBody KycDecisionRequest request,
            HttpServletRequest httpRequest
    ) {
        Object attribute = httpRequest.getAttribute(RequestIdFilter.ATTRIBUTE_NAME);
        String requestId = attribute instanceof String value && value.matches("[a-zA-Z0-9._-]{1,128}")
                ? value : UUID.randomUUID().toString();

        return noStore(adminKycService.decide(
                UUID.fromString(jwt.getSubject()), applicationId, request, requestId));
    }

    private <T> ResponseEntity<T> noStore(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
