package com.hdev.Drive_Service.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileValidationServiceTest {

    private final FileValidationService service = new FileValidationService();

    @Test
    void stripsWindowsClientPathAndKeepsBasename() {
        assertEquals(
                "report.pdf",
                service.sanitizeFilename("C:\\Users\\harshal\\Documents\\report.pdf")
        );
    }

    @Test
    void stripsUnixClientPathAndKeepsBasename() {
        assertEquals(
                "report.pdf",
                service.sanitizeFilename("/home/harshal/report.pdf")
        );
    }

    @Test
    void removesControlAndUnicodeFormatCharacters() {
        assertEquals(
                "safe-file.pdf",
                service.sanitizeFilename("safe-\u0000file\u202E.pdf")
        );
    }

    @Test
    void removesTrailingDotsAndSpaces() {
        assertEquals(
                "report.pdf",
                service.sanitizeFilename("report.pdf... ")
        );
    }

    @Test
    void rejectsEmptyOrPathOnlyNames() {
        assertThrows(ResponseStatusException.class,
                () -> service.sanitizeFilename(""));
        assertThrows(ResponseStatusException.class,
                () -> service.sanitizeFilename("C:\\Users\\"));
    }

    @Test
    void rejectsNamesLongerThan255Characters() {
        String longName = "a".repeat(251) + ".pdf";

        assertThrows(
                ResponseStatusException.class,
                () -> service.sanitizeFilename(longName)
        );
    }
}
