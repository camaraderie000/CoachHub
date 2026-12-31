package com.coachhub.coach.storage;

import com.coachhub.coach.config.MinioProperties;
import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.UUID;

@Service
public class MinioFileStorage implements FileStorage {

    private final MinioClient minioClient;

    private final FileValidator fileValidator;

    private final String bucket;

    private final int maxFileSize;

    public MinioFileStorage(
            MinioClient minioClient,
            FileValidator fileValidator,
            MinioProperties properties
    ) {
        this.minioClient = minioClient;
        this.fileValidator = fileValidator;
        this.bucket = properties.bucket();

        this.maxFileSize = Math.toIntExact(
                properties.maxFileSize().toBytes()
        );
    }

    @Override
    public StoredFile upload(MultipartFile file) {

        FileValidator.ValidatedFile validatedFile =
                fileValidator.validate(file);

        UUID fileKey = UUID.randomUUID();

        byte[] content = validatedFile.content();

        try (ByteArrayInputStream inputStream =
                     new ByteArrayInputStream(content)) {

            PutObjectArgs arguments = PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(fileKey.toString())
                    .stream(
                            inputStream,
                            content.length,
                            -1
                    )
                    .contentType(validatedFile.contentType())
                    .build();

            minioClient.putObject(arguments);

            return new StoredFile(
                    fileKey,
                    validatedFile.originalFilename(),
                    validatedFile.contentType(),
                    content.length
            );

        } catch (MinioException
                 | IOException
                 | GeneralSecurityException exception) {

            throw unavailable();
        }
    }

    @Override
    public byte[] download(UUID fileKey) {

        validateFileKey(fileKey);

        GetObjectArgs arguments = GetObjectArgs.builder()
                .bucket(bucket)
                .object(fileKey.toString())
                .build();

        try (GetObjectResponse response =
                     minioClient.getObject(arguments)) {

            byte[] content = response.readNBytes(
                    maxFileSize + 1
            );

            if (content.length == 0
                    || content.length > maxFileSize) {

                throw unavailable();
            }

            return content;

        } catch (ErrorResponseException exception) {

            if (isMissingObject(exception)) {

                throw new BusinessException(
                        ErrorCode.FILE_NOT_FOUND
                );
            }

            throw unavailable();

        } catch (MinioException
                 | IOException
                 | GeneralSecurityException exception) {

            throw unavailable();
        }
    }

    @Override
    public void delete(UUID fileKey) {

        validateFileKey(fileKey);

        RemoveObjectArgs arguments =
                RemoveObjectArgs.builder()
                        .bucket(bucket)
                        .object(fileKey.toString())
                        .build();

        try {

            minioClient.removeObject(arguments);

        } catch (ErrorResponseException exception) {

            if (isMissingObject(exception)) {
                return;
            }

            throw unavailable();

        } catch (MinioException
                 | IOException
                 | GeneralSecurityException exception) {

            throw unavailable();
        }
    }

    private boolean isMissingObject(
            ErrorResponseException exception
    ) {
        return exception.errorResponse() != null
                && "NoSuchKey".equals(
                exception.errorResponse().code()
        );
    }

    private void validateFileKey(UUID fileKey) {

        if (fileKey == null) {

            throw new BusinessException(
                    ErrorCode.FILE_NOT_FOUND
            );
        }
    }

    private BusinessException unavailable() {

        return new BusinessException(
                ErrorCode.FILE_STORAGE_UNAVAILABLE
        );
    }
}