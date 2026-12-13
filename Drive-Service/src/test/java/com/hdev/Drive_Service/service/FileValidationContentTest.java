package com.hdev.Drive_Service.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class FileValidationContentTest {

    private final FileValidationService service = new FileValidationService();

    @Test
    void acceptsPdfWhenContentMatchesPdfExtension() {
        MockMultipartFile file = file(
                "report.pdf",
                "application/pdf",
                "%PDF-1.7\nNexDrive test document".getBytes()
        );

        assertEquals("application/pdf", service.validateAndDetect(file));
    }

    @Test
    void acceptsPlainTextWhenContentMatchesTxtExtension() {
        MockMultipartFile file = file(
                "notes.txt",
                "text/plain",
                "NexDrive security validation test".getBytes()
        );

        assertEquals("text/plain", service.validateAndDetect(file));
    }

    @Test
    void rejectsContentWhoseDetectedTypeDoesNotMatchExtension() {
        MockMultipartFile file = file(
                "fake.pdf",
                "application/pdf",
                "this is ordinary plain text, not a PDF".getBytes()
        );

        assertThrows(ResponseStatusException.class,
                () -> service.validateAndDetect(file));
    }

    @Test
    void rejectsFileTypesOutsideTheAllowList() {
        MockMultipartFile file = file(
                "payload.exe",
                "application/octet-stream",
                new byte[]{'M', 'Z', 0, 0}
        );

        assertThrows(ResponseStatusException.class,
                () -> service.validateAndDetect(file));
    }

    @Test
    void rejectsEmptyUploads() {
        MockMultipartFile file = file("empty.txt", "text/plain", new byte[0]);

        assertThrows(ResponseStatusException.class,
                () -> service.validateAndDetect(file));
    }

    @Test
    void rejectsFilesLargerThanTenMegabytes() {
        byte[] oversized = new byte[10 * 1024 * 1024 + 1];
        oversized[0] = 'N';
        oversized[1] = 'e';
        oversized[2] = 'x';

        MockMultipartFile file = file(
                "large.txt",
                "text/plain",
                oversized
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validateAndDetect(file)
        );

        assertEquals(413, exception.getStatusCode().value());
    }

    @Test
    void ignoresClientSuppliedContentTypeAndUsesDetectedContent() {
        MockMultipartFile file = file(
                "notes.txt",
                "application/x-msdownload",
                "harmless text".getBytes()
        );

        assertEquals("text/plain", service.validateAndDetect(file));
    }

    private static MockMultipartFile file(
            String filename,
            String contentType,
            byte[] content
    ) {
        return new MockMultipartFile(
                "file",
                filename,
                contentType,
                content
        );
    }
}
