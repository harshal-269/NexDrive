package com.hdev.Drive_Service.service;

import org.apache.tika.Tika;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Upload allow-list and content-signature validation.
 * Never trusts the browser-supplied Content-Type.
 */
@Service
public class FileValidationService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;

    // Conservative initial allow-list. OOXML formats can be added after parser tests.
    private static final Map<String, Set<String>> ALLOWED_TYPES = Map.ofEntries(
            Map.entry("jpg", Set.of("image/jpeg")),
            Map.entry("jpeg", Set.of("image/jpeg")),
            Map.entry("png", Set.of("image/png")),
            Map.entry("gif", Set.of("image/gif")),
            Map.entry("webp", Set.of("image/webp")),
            Map.entry("pdf", Set.of("application/pdf")),
            Map.entry("txt", Set.of("text/plain")),
            Map.entry("csv", Set.of("text/plain", "text/csv", "application/csv")),
            Map.entry("zip", Set.of("application/zip", "application/x-zip-compressed"))
    );

    private final Tika tika = new Tika();

    public String validateAndDetect(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw badRequest("Please select a non-empty file");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Maximum file size is 10 MB"
            );
        }

        String filename = file.getOriginalFilename();
        if (filename == null || filename.isBlank()) {
            throw badRequest("File name is required");
        }

        String normalized = filename.trim().toLowerCase(Locale.ROOT);
        int dot = normalized.lastIndexOf('.');
        if (dot <= 0 || dot == normalized.length() - 1) {
            throw badRequest("File extension is missing or not supported");
        }

        Set<String> expected = ALLOWED_TYPES.get(normalized.substring(dot + 1));
        if (expected == null) {
            throw badRequest("This file type is not allowed");
        }

        try (var input = file.getInputStream()) {
            String detected = tika.detect(input, filename).toLowerCase(Locale.ROOT);
            if (!expected.contains(detected)) {
                throw badRequest(
                        "File content does not match its extension or is not supported"
                );
            }
            return detected;
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read uploaded file",
                    exception
            );
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
