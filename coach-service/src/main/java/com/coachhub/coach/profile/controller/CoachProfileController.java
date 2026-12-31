package com.coachhub.coach.profile.controller;

import com.coachhub.coach.client.PublicUserResponse;
import com.coachhub.coach.client.UserServiceClient;
import com.coachhub.coach.profile.dto.CoachResponse;
import com.coachhub.coach.profile.dto.CreateCoachRequest;
import com.coachhub.coach.profile.dto.UpdateCoachRequest;
import com.coachhub.coach.profile.service.CoachProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/coaches")
public class CoachProfileController {

    private final CoachProfileService coachService;

    private final UserServiceClient userServiceClient;

    public CoachProfileController(
            CoachProfileService coachService,
            UserServiceClient userServiceClient
    ) {
        this.coachService = coachService;
        this.userServiceClient = userServiceClient;
    }

    @PostMapping
    public ResponseEntity<CoachResponse> createCoach(

            @AuthenticationPrincipal Jwt jwt,

            @Valid @RequestBody CreateCoachRequest request

    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        PublicUserResponse account =
                userServiceClient.requireActiveUser(userId);

        CoachResponse response =
                coachService.create(account, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/me")
    public CoachResponse getCurrentCoach(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        userServiceClient.requireActiveUser(userId);

        return coachService.getCurrentCoach(userId);
    }

    @PatchMapping("/me")
    public CoachResponse updateCoach(

            @AuthenticationPrincipal Jwt jwt,

            @Valid @RequestBody UpdateCoachRequest request

    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        userServiceClient.requireActiveUser(userId);

        return coachService.update(userId, request);
    }
}