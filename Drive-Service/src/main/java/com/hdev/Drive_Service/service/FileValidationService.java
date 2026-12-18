package com.hdev.Drive_Service.service;

import org.apache.tika.Tika;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Upload allow-list, safe display filename handling, and content-signature validation.
 * Never trusts the browser-supplied Content-Type.
 */
@Service
public class FileValidationService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;

    // Explicit allow-list for safe document formats. Executables and unknown types stay blocked.
    private static final Map<String, Set<String>> ALLOWED_TYPES = Map.ofEntries(
            Map.entry("jpg", Set.of("image/jpeg")),
            Map.entry("jpeg", Set.of("image/jpeg")),
            Map.entry("png", Set.of("image/png")),
            Map.entry("gif", Set.of("image/gif")),
            Map.entry("webp", Set.of("image/webp")),
            Map.entry("pdf", Set.of("application/pdf")),
            Map.entry("doc", Set.of("application/msword")),
            Map.entry("docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document")),
            Map.entry("xls", Set.of("application/vnd.ms-excel")),
            Map.entry("xlsx", Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")),
            Map.entry("ppt", Set.of("application/vnd.ms-powerpoint")),
            Map.entry("pptx", Set.of("application/vnd.openxmlformats-officedocument.presentationml.presentation")),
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

        String filename = sanitizeFilename(file.getOriginalFilename());
        String normalized = filename.toLowerCase(Locale.ROOT);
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

    /**
     * Converts a client-supplied filename into a safe display name.
     * Physical storage always uses a server-generated UUID, never this value.
     */
    public String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw badRequest("File name is required");
        }

        String normalized = Normalizer.normalize(
                originalFilename,
                Normalizer.Form.NFC
        );

        // Browsers may send a full Windows or Unix path instead of a basename.
        int separator = Math.max(
                normalized.lastIndexOf('/'),
                normalized.lastIndexOf('\\')
        );
        String basename = normalized.substring(separator + 1);

        StringBuilder safe = new StringBuilder(basename.length());
        for (int offset = 0; offset < basename.length();) {
            int codePoint = basename.codePointAt(offset);
            offset += Character.charCount(codePoint);

            int type = Character.getType(codePoint);
            if (Character.isISOControl(codePoint)
                    || type == Character.FORMAT
                    || type == Character.LINE_SEPARATOR
                    || type == Character.PARAGRAPH_SEPARATOR) {
                continue;
            }

            safe.appendCodePoint(codePoint);
        }

        String result = safe.toString().trim();

        // Windows ignores trailing dots/spaces; remove them to avoid ambiguous names.
        int end = result.length();
        while (end > 0 && (result.charAt(end - 1) == '.' || result.charAt(end - 1) == ' ')) {
            end--;
        }
        result = result.substring(0, end);

        if (result.isBlank()
                || result.equals(".")
                || result.equals("..")
                || result.length() > 255
                || result.indexOf('/') >= 0
                || result.indexOf('\\') >= 0) {
            throw badRequest("Use a valid file name up to 255 characters");
        }

        return result;
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
