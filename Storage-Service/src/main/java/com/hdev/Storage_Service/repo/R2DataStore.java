
package com.hdev.Storage_Service.repo;

import com.hdev.Storage_Service.config.R2Properties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Repository
@ConditionalOnProperty(
        name = "storage.provider",
        havingValue = "r2"
)
public class R2DataStore implements ObjectStorage {

    private final S3Client s3Client;
    private final String bucket;

    public R2DataStore(S3Client s3Client, R2Properties properties) {
        this.s3Client = s3Client;
        this.bucket = properties.bucket();
    }

    @Override
    public void put(UUID id, InputStream input) throws IOException {

        String key = objectKey(id);

        // Use a temporary file to determine content length
        // without loading the entire upload into memory.
        Path temporaryFile = Files.createTempFile(
                "nexdrive-r2-",
                ".upload"
        );

        try {
            Files.copy(
                    input,
                    temporaryFile,
                    StandardCopyOption.REPLACE_EXISTING
            );

            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .ifNoneMatch("*")
                    .build();

            s3Client.putObject(
                    request,
                    RequestBody.fromFile(temporaryFile)
            );

        } catch (S3Exception exception) {

            int status = exception.statusCode();

            if (status == 412 || status == 409) {
                throw new IOException(
                        "Storage object already exists or a conflicting upload occurred",
                        exception
                );
            }

            throw new IOException(
                    "Failed to upload object to Cloudflare R2",
                    exception
            );

        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    @Override
    public Resource get(UUID id) {

        String key = objectKey(id);

        try {
            ResponseInputStream<GetObjectResponse> response =
                    s3Client.getObject(
                            GetObjectRequest.builder()
                                    .bucket(bucket)
                                    .key(key)
                                    .build()
                    );

            return new InputStreamResource(response);

        } catch (S3Exception exception) {

            if (exception.statusCode() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Content not found"
                );
            }

            throw exception;
        }
    }

    @Override
    public void delete(UUID id) throws IOException {

        String key = objectKey(id);

        try {
            s3Client.deleteObject(
                    DeleteObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .build()
            );

        } catch (S3Exception exception) {
            throw new IOException(
                    "Failed to delete object from Cloudflare R2",
                    exception
            );
        }
    }

    private String objectKey(UUID id) {

        if (id == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Storage object ID is required"
            );
        }

        return id.toString();
    }
}
