package com.coachhub.coach.kyc.controller;

import com.coachhub.coach.kyc.dto.DownloadedDocument;
import com.coachhub.coach.kyc.dto.KycApplicationResponse;
import com.coachhub.coach.kyc.dto.KycDocumentResponse;
import com.coachhub.coach.kyc.entity.KycDocumentType;
import com.coachhub.coach.kyc.service.KycApplicationService;
import com.coachhub.coach.kyc.service.KycDocumentService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/kyc")
public class KycController {

    private final KycApplicationService applicationService;

    private final KycDocumentService documentService;

    public KycController(
            KycApplicationService applicationService,
            KycDocumentService documentService
    ) {
        this.applicationService = applicationService;
        this.documentService = documentService;
    }

    @PostMapping("/applications")
    public ResponseEntity<KycApplicationResponse> create(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        KycApplicationResponse response =
                applicationService.create(userId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/applications/me")
    public ResponseEntity<KycApplicationResponse> getCurrent(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        KycApplicationResponse response =
                applicationService.getCurrent(userId);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @PostMapping(
            value = "/applications/{applicationId}/documents",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<KycDocumentResponse> upload(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID applicationId,
            @RequestParam("documentType")
            KycDocumentType documentType,
            @RequestPart("file") MultipartFile file
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        KycDocumentResponse response = documentService.upload(
                userId,
                applicationId,
                documentType,
                file
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/applications/{applicationId}/submit")
    public ResponseEntity<KycApplicationResponse> submit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID applicationId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        KycApplicationResponse response =
                applicationService.submit(
                        userId,
                        applicationId
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/documents/{documentId}")
    public ResponseEntity<byte[]> download(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID documentId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        DownloadedDocument document =
                documentService.download(
                        userId,
                        documentId
                );

        ContentDisposition disposition =
                ContentDisposition.attachment()
                        .filename(
                                document.originalFilename(),
                                StandardCharsets.UTF_8
                        )
                        .build();

        return ResponseEntity
                .ok()
                .contentType(
                        MediaType.parseMediaType(
                                document.contentType()
                        )
                )
                .contentLength(document.content().length)
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )
                .body(document.content());
    }
}