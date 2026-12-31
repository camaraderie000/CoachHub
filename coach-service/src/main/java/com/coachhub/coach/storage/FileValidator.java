package com.coachhub.coach.storage;

import com.coachhub.coach.config.MinioProperties;
import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Component
public class FileValidator {

    private static final int MAX_FILENAME_LENGTH = 255;

    private final int maxFileSize;

    public FileValidator(MinioProperties properties) {

        this.maxFileSize = Math.toIntExact(
                properties.maxFileSize().toBytes()
        );

        if (maxFileSize <= 0
                || maxFileSize > 5 * 1024 * 1024) {

            throw new IllegalArgumentException(
                    "Invalid file size limit"
            );
        }
    }

    public ValidatedFile validate(MultipartFile file) {

        validateSize(file);

        String filename = validateFilename(
                file.getOriginalFilename()
        );

        String extension = extractExtension(filename);

        AllowedFileType type = AllowedFileType.resolve(
                extension,
                file.getContentType()
        );

        byte[] content = readContent(file);

        if (!type.matchesSignature(content)) {

            throw new BusinessException(
                    ErrorCode.INVALID_FILE_SIGNATURE
            );
        }

        return new ValidatedFile(
                filename,
                type.getContentType(),
                content
        );
    }

    private void validateSize(MultipartFile file) {

        if (file == null || file.isEmpty()) {

            throw new BusinessException(
                    ErrorCode.FILE_EMPTY
            );
        }

        if (file.getSize() > maxFileSize) {

            throw new BusinessException(
                    ErrorCode.FILE_TOO_LARGE
            );
        }
    }

    private String validateFilename(String filename) {

        if (filename == null
                || filename.isBlank()
                || filename.length() > MAX_FILENAME_LENGTH) {

            throw invalidFilename();
        }

        String normalized = filename.strip();

        if (normalized.contains("/")
                || normalized.contains("\\")
                || normalized.contains("..")
                || normalized.contains(":")
                || normalized.startsWith(".")
                || normalized.endsWith(".")) {

            throw invalidFilename();
        }

        if (normalized.chars()
                .anyMatch(Character::isISOControl)) {

            throw invalidFilename();
        }

        return normalized;
    }

    private String extractExtension(String filename) {

        int index = filename.lastIndexOf('.');

        if (index <= 0 || index == filename.length() - 1) {

            throw new BusinessException(
                    ErrorCode.FILE_TYPE_NOT_ALLOWED
            );
        }

        return filename.substring(index + 1);
    }

    private byte[] readContent(MultipartFile file) {

        try (InputStream inputStream = file.getInputStream()) {

            byte[] content = inputStream.readNBytes(
                    maxFileSize + 1
            );

            if (content.length == 0) {

                throw new BusinessException(
                        ErrorCode.FILE_EMPTY
                );
            }

            if (content.length > maxFileSize) {

                throw new BusinessException(
                        ErrorCode.FILE_TOO_LARGE
                );
            }

            return content;

        } catch (IOException exception) {

            throw new BusinessException(
                    ErrorCode.FILE_STORAGE_UNAVAILABLE
            );
        }
    }

    private BusinessException invalidFilename() {

        return new BusinessException(
                ErrorCode.INVALID_FILE_NAME
        );
    }

    public record ValidatedFile(

            String originalFilename,

            String contentType,

            byte[] content

    ) {

        @Override
        public String toString() {
            return "ValidatedFile[REDACTED]";
        }
    }
}