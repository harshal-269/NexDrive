
package com.hdev.Storage_Service.repo;

import com.hdev.Storage_Service.config.StorageProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Repository
@ConditionalOnProperty(
        name = "storage.provider",
        havingValue = "filesystem",
        matchIfMissing = true
)
public class DataStore implements ObjectStorage {

    private final Path root;

    public DataStore(StorageProperties properties) throws IOException {
        Path configuredRoot = Path.of(properties.directory())
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(configuredRoot);

        // Resolve the configured directory once so later checks use its
        // canonical location, even when the configured path contains symlinks.
        this.root = configuredRoot.toRealPath();
    }

    @Override
    public void put(UUID id, InputStream input) throws IOException {
        Path target = objectPath(id);

        // Do not silently overwrite an existing object.
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Storage object already exists");
        }

        Path temporary = Files.createTempFile(root, ".nexdrive-upload-", ".tmp");

        try {
            Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);

            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    @Override
    public Resource get(UUID id) {
        Path path = objectPath(id);

        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Content not found"
            );
        }

        return new FileSystemResource(path);
    }

    @Override
    public void delete(UUID id) throws IOException {
        Path path = objectPath(id);

        if (Files.isSymbolicLink(path)) {
            throw new IOException("Storage object path must not be a symbolic link");
        }

        Files.deleteIfExists(path);
    }

    private Path objectPath(UUID id) {
        if (id == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Storage object ID is required"
            );
        }

        Path path = root.resolve(id.toString()).normalize();

        if (!path.startsWith(root) || path.equals(root)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid storage object path"
            );
        }

        return path;
    }
}
