package com.coachhub.coach.storage;

import java.util.UUID;

public record StoredFile(
        UUID fileKey,
        String originalFilename,
        String contentType,
        long fileSize
) {
    @Override
    public String toString() {

        return "StoredFile[contentType="
                + contentType
                + ", fileSize="
                + fileSize
                + "]";
    }
}