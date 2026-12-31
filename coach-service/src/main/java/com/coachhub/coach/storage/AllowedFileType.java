package com.coachhub.coach.storage;

import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;

import java.util.Locale;
import java.util.Set;

public enum AllowedFileType {

    PDF(
            "application/pdf",
            Set.of("pdf"),
            new byte[]{
                    0x25,
                    0x50,
                    0x44,
                    0x46,
                    0x2D
            }
    ),

    JPEG(
            "image/jpeg",
            Set.of("jpg", "jpeg"),
            new byte[]{
                    (byte) 0xFF,
                    (byte) 0xD8,
                    (byte) 0xFF
            }
    ),

    PNG(
            "image/png",
            Set.of("png"),
            new byte[]{
                    (byte) 0x89,
                    0x50,
                    0x4E,
                    0x47,
                    0x0D,
                    0x0A,
                    0x1A,
                    0x0A
            }
    );

    private final String contentType;

    private final Set<String> extensions;

    private final byte[] signature;

    AllowedFileType(
            String contentType,
            Set<String> extensions,
            byte[] signature
    ) {
        this.contentType = contentType;
        this.extensions = extensions;
        this.signature = signature.clone();
    }

    public String getContentType() {
        return contentType;
    }

    public static AllowedFileType resolve(
            String extension,
            String contentType
    ) {
        if (extension == null || contentType == null) {

            throw new BusinessException(
                    ErrorCode.FILE_TYPE_NOT_ALLOWED
            );
        }

        String normalizedExtension =
                extension.toLowerCase(Locale.ROOT);

        for (AllowedFileType type : values()) {

            if (type.extensions.contains(normalizedExtension)
                    && type.contentType.equalsIgnoreCase(contentType)) {

                return type;
            }
        }

        throw new BusinessException(
                ErrorCode.FILE_TYPE_NOT_ALLOWED
        );
    }

    public boolean matchesSignature(byte[] content) {

        if (content.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {

            if (content[i] != signature[i]) {
                return false;
            }
        }

        return true;
    }
}