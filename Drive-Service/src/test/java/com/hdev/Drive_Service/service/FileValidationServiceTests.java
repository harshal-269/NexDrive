package com.hdev.Drive_Service.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileValidationServiceTests {

    private final FileValidationService service = new FileValidationService();

    @Test
    void sanitizeFilenameStripsWindowsClientPath() {
        assertEquals("report.pdf",
                service.sanitizeFilename("C:\\Users\\Harshal\\Documents\\report.pdf"));
    }

    @Test
    void sanitizeFilenameStripsUnixClientPath() {
        assertEquals("report.pdf",
                service.sanitizeFilename("/home/harshal/report.pdf"));
    }

    @Test
    void sanitizeFilenameRemovesControlAndFormattingCharacters() {
        assertEquals("report.pdf",
                service.sanitizeFilename("re\u0000po\u200Brt.pdf"));
    }

    @Test
    void sanitizeFilenameRemovesTrailingDotsAndSpaces() {
        assertEquals("report.pdf",
                service.sanitizeFilename("report.pdf...  "));
    }

    @Test
    void sanitizeFilenameRejectsBlankBasename() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.sanitizeFilename("C:\\temp\\")
        );
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void sanitizeFilenameRejectsNamesLongerThan255Characters() {
        String filename = "a".repeat(251) + ".pdf";
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.sanitizeFilename(filename)
        );
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
