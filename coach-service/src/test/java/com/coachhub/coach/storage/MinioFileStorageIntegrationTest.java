package com.coachhub.coach.storage;

import com.coachhub.coach.config.MinioConfig;
import com.coachhub.coach.config.MinioProperties;
import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import io.minio.MinioClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIfSystemProperty(
        named = "minio.integration",
        matches = "true"
)
class MinioFileStorageIntegrationTest {

    private final List<UUID> createdObjects =
            new ArrayList<>();

    private FileStorage storage;

    @BeforeEach
    void setUp() throws IOException {

        Properties env = loadEnvironment();

        String port = env.getProperty(
                "MINIO_API_PORT",
                "9000"
        );

        MinioProperties properties = new MinioProperties(
                "http://localhost:" + port,
                required(env, "COACH_MINIO_ACCESS_KEY"),
                required(env, "COACH_MINIO_SECRET_KEY"),
                required(env, "COACH_MINIO_BUCKET"),
                DataSize.ofMegabytes(5),
                Duration.ofSeconds(3),
                Duration.ofSeconds(10),
                Duration.ofSeconds(10)
        );

        MinioClient client = new MinioConfig()
                .minioClient(properties);

        storage = new MinioFileStorage(
                client,
                new FileValidator(properties),
                properties
        );
    }

    @AfterEach
    void cleanUp() {

        if (storage == null) {
            return;
        }

        for (UUID fileKey : createdObjects) {
            storage.delete(fileKey);
        }

        createdObjects.clear();
    }

    @Test
    void shouldUploadFileToMinio() {

        StoredFile stored = uploadTestFile();

        assertThat(stored.fileKey()).isNotNull();

        assertThat(stored.originalFilename())
                .isEqualTo("certificate.pdf");

        assertThat(stored.contentType())
                .isEqualTo("application/pdf");

        assertThat(stored.fileSize())
                .isEqualTo(pdfContent().length);
    }

    @Test
    void shouldDownloadUploadedFile() {

        StoredFile stored = uploadTestFile();

        byte[] downloaded = storage.download(
                stored.fileKey()
        );

        assertThat(downloaded)
                .containsExactly(pdfContent());
    }

    @Test
    void shouldDeleteFile() {

        StoredFile stored = uploadTestFile();

        storage.delete(stored.fileKey());

        assertThatThrownBy(() ->
                storage.download(stored.fileKey())
        )
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FILE_NOT_FOUND);
    }

    @Test
    void shouldAllowRepeatedDelete() {

        StoredFile stored = uploadTestFile();

        storage.delete(stored.fileKey());

        storage.delete(stored.fileKey());

        assertThatThrownBy(() ->
                storage.download(stored.fileKey())
        )
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FILE_NOT_FOUND);
    }

    @Test
    void shouldGenerateDifferentKeysForSameFilename() {

        StoredFile first = uploadTestFile();

        StoredFile second = uploadTestFile();

        assertThat(first.fileKey())
                .isNotEqualTo(second.fileKey());

        assertThat(storage.download(first.fileKey()))
                .containsExactly(pdfContent());

        assertThat(storage.download(second.fileKey()))
                .containsExactly(pdfContent());
    }

    @Test
    void shouldRejectUnknownObject() {

        assertThatThrownBy(() ->
                storage.download(UUID.randomUUID())
        )
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FILE_NOT_FOUND);
    }

    private StoredFile uploadTestFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "certificate.pdf",
                "application/pdf",
                pdfContent()
        );

        StoredFile stored = storage.upload(file);

        createdObjects.add(stored.fileKey());

        return stored;
    }

    private byte[] pdfContent() {

        return """
                %PDF-1.7
                Synthetic CoachHub integration test document
                %%EOF
                """.getBytes(StandardCharsets.US_ASCII);
    }

    private Properties loadEnvironment() throws IOException {

        Path envFile = Path.of(".env");

        if (!Files.isRegularFile(envFile)) {

            envFile = Path.of("..", ".env");
        }

        Properties properties = new Properties();

        try (Reader reader = Files.newBufferedReader(
                envFile,
                StandardCharsets.UTF_8
        )) {

            properties.load(reader);
        }

        return properties;
    }

    private String required(
            Properties properties,
            String key
    ) {
        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {

            throw new IllegalStateException(
                    "Missing environment property: " + key
            );
        }

        return value;
    }
}