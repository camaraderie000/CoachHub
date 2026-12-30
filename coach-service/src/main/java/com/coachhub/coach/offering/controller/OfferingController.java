package com.coachhub.coach.offering.controller;

import com.coachhub.coach.client.UserServiceClient;
import com.coachhub.coach.offering.dto.CreateOfferingRequest;
import com.coachhub.coach.offering.dto.OfferingResponse;
import com.coachhub.coach.offering.dto.UpdateOfferingRequest;
import com.coachhub.coach.offering.service.OfferingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/coaches/me/offerings")
public class OfferingController {

    private final OfferingService offeringService;

    private final UserServiceClient userServiceClient;

    public OfferingController(
            OfferingService offeringService,
            UserServiceClient userServiceClient
    ) {
        this.offeringService = offeringService;
        this.userServiceClient = userServiceClient;
    }

    @PostMapping
    public ResponseEntity<OfferingResponse> createOffering(

            @AuthenticationPrincipal Jwt jwt,

            @Valid @RequestBody CreateOfferingRequest request

    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        userServiceClient.requireActiveUser(userId);

        OfferingResponse response =
                offeringService.create(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public List<OfferingResponse> getMyOfferings(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        userServiceClient.requireActiveUser(userId);

        return offeringService.getMyOfferings(userId);
    }

    @PatchMapping("/{offeringId}")
    public OfferingResponse updateOffering(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable("offeringId") UUID offeringId,

            @Valid @RequestBody UpdateOfferingRequest request

    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        userServiceClient.requireActiveUser(userId);

        return offeringService.update(
                userId,
                offeringId,
                request
        );
    }
}