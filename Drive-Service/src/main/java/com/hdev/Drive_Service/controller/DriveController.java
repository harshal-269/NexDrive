
package com.hdev.Drive_Service.controller;

import com.hdev.Drive_Service.dto.FileDownload;
import com.hdev.Drive_Service.dto.FolderRequest;
import com.hdev.Drive_Service.dto.StorageUsageResponse;
import com.hdev.Drive_Service.model.DriveItem;
import com.hdev.Drive_Service.service.DriveService;

import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class DriveController {

    private final DriveService drive;

    public DriveController(DriveService drive) {
        this.drive = drive;
    }

    @PostMapping("/folders")
    @ResponseStatus(HttpStatus.CREATED)
    public DriveItem folder(
            @Valid @RequestBody FolderRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID ownerId = authenticatedUserId(jwt);

        return drive.createFolder(
                request.name(),
                request.parentId(),
                ownerId
        );
    }

    @GetMapping("/items")
    public List<DriveItem> list(
            @RequestParam(required = false) UUID parentId,
            @AuthenticationPrincipal Jwt jwt) {

        return drive.list(parentId, authenticatedUserId(jwt));
    }

    @GetMapping("/items/{id}")
    public DriveItem getItem(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return drive.getItem(id, authenticatedUserId(jwt));
    }

    @PostMapping(
            value = "/files",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public DriveItem upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) UUID parentId,
            @AuthenticationPrincipal Jwt jwt) {

        return drive.upload(
                file,
                parentId,
                authenticatedUserId(jwt)
        );
    }

    @GetMapping("/files/download/{id}")
    public ResponseEntity<StreamingResponseBody> download(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        FileDownload download =
                drive.download(id, authenticatedUserId(jwt));

        StreamingResponseBody responseBody = outputStream -> {
            try {
                download.writeTo(outputStream);
            } catch (Exception exception) {
                throw new IOException(
                        "Failed to stream file download",
                        exception
                );
            } finally {
                try {
                    download.close();
                } catch (Exception exception) {
                    throw new IOException(
                            "Failed to close downloaded file",
                            exception
                    );
                }
            }
        };

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(
                                        download.name(),
                                        StandardCharsets.UTF_8
                                )
                                .build()
                                .toString()
                )
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(download.size())
                .body(responseBody);
    }

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        drive.trash(id, authenticatedUserId(jwt));
    }

    @DeleteMapping("/items/{id}/permanent")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void permanentlyDeleteFromDrive(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        drive.permanentlyDeleteActive(id, authenticatedUserId(jwt));
    }

    @GetMapping("/bin")
    public List<DriveItem> listBin(@AuthenticationPrincipal Jwt jwt) {
        return drive.listBin(authenticatedUserId(jwt));
    }

    @PostMapping("/bin/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restore(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        drive.restore(id, authenticatedUserId(jwt));
    }

    @DeleteMapping("/bin/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void permanentlyDelete(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        drive.permanentlyDelete(id, authenticatedUserId(jwt));
    }

    @DeleteMapping("/bin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void emptyBin(@AuthenticationPrincipal Jwt jwt) {
        drive.emptyBin(authenticatedUserId(jwt));
    }

    // Returns storage usage belonging only to the authenticated user.
    @GetMapping("/storage/usage")
    public StorageUsageResponse getStorageUsage(
            @AuthenticationPrincipal Jwt jwt) {

        UUID ownerId = authenticatedUserId(jwt);

        return drive.getStorageUsage(ownerId);
    }

    private UUID authenticatedUserId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required"
            );
        }

        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authenticated user"
            );
        }
    }
}
