package com.coachhub.coach.kyc.dto;

public record DownloadedDocument(
        String originalFilename,
        String contentType,
        byte[] content
) {
    @Override
    public String toString() {
        return "DownloadedDocument[REDACTED]";
    }
}