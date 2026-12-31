package com.coachhub.coach.storage;

import com.coachhub.coach.config.MinioProperties;
import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileValidatorTest {

    private static final int MAX_SIZE = 5 * 1024 * 1024;

    private FileValidator validator;

    @BeforeEach
    void setUp() {

        MinioProperties properties = new MinioProperties(
                "http://localhost:9000",
                "test-access",
                "test-secret",
                "kyc-documents",
                DataSize.ofMegabytes(5),
                Duration.ofSeconds(3),
                Duration.ofSeconds(10),
                Duration.ofSeconds(10)
        );

        validator = new FileValidator(properties);
    }

    @Test
    void shouldAcceptPdf() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "certificate.pdf",
                "application/pdf",
                pdfContent()
        );

        var result = validator.validate(file);

        assertThat(result.originalFilename())
                .isEqualTo("certificate.pdf");

        assertThat(result.contentType())
                .isEqualTo("application/pdf");

        assertThat(result.content())
                .containsExactly(pdfContent());
    }

    @Test
    void shouldAcceptPng() {

        byte[] content = {
                (byte) 0x89,
                0x50,
                0x4E,
                0x47,
                0x0D,
                0x0A,
                0x1A,
                0x0A
        };

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "photo.png",
                "image/png",
                content
        );

        var result = validator.validate(file);

        assertThat(result.contentType())
                .isEqualTo("image/png");
    }

    @Test
    void shouldAcceptJpeg() {

        byte[] content = {
                (byte) 0xFF,
                (byte) 0xD8,
                (byte) 0xFF,
                (byte) 0xE0
        };

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "photo.jpg",
                "image/jpeg",
                content
        );

        var result = validator.validate(file);

        assertThat(result.contentType())
                .isEqualTo("image/jpeg");
    }

    @Test
    void shouldAcceptUppercaseExtension() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "certificate.PDF",
                "application/pdf",
                pdfContent()
        );

        var result = validator.validate(file);

        assertThat(result.contentType())
                .isEqualTo("application/pdf");
    }

    @Test
    void shouldRejectEmptyFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "certificate.pdf",
                "application/pdf",
                new byte[0]
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FILE_EMPTY);
    }

    @Test
    void shouldRejectTooLargeFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "certificate.pdf",
                "application/pdf",
                new byte[MAX_SIZE + 1]
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FILE_TOO_LARGE);
    }

    @Test
    void shouldAcceptExactlyFiveMiB() {

        byte[] content = new byte[MAX_SIZE];

        byte[] signature = "%PDF-".getBytes(
                StandardCharsets.US_ASCII
        );

        System.arraycopy(
                signature,
                0,
                content,
                0,
                signature.length
        );

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "certificate.pdf",
                "application/pdf",
                content
        );

        var result = validator.validate(file);

        assertThat(result.content()).hasSize(MAX_SIZE);
    }

    @Test
    void shouldRejectUnsupportedType() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "document.txt",
                "text/plain",
                "Test document".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FILE_TYPE_NOT_ALLOWED);
    }

    @Test
    void shouldRejectInvalidSignature() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "document.pdf",
                "application/pdf",
                "Plain text".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_FILE_SIGNATURE);
    }

    @Test
    void shouldRejectMismatchedContentType() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "document.pdf",
                "image/png",
                pdfContent()
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FILE_TYPE_NOT_ALLOWED);
    }

    @Test
    void shouldRejectRelativePath() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "../certificate.pdf",
                "application/pdf",
                pdfContent()
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_FILE_NAME);
    }

    @Test
    void shouldRejectWindowsPath() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "C:\\documents\\certificate.pdf",
                "application/pdf",
                pdfContent()
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_FILE_NAME);
    }

    @Test
    void shouldRejectFileWithoutExtension() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "certificate",
                "application/pdf",
                pdfContent()
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FILE_TYPE_NOT_ALLOWED);
    }

    private byte[] pdfContent() {

        return """
                %PDF-1.7
                Synthetic CoachHub document
                %%EOF
                """.getBytes(StandardCharsets.US_ASCII);
    }
}