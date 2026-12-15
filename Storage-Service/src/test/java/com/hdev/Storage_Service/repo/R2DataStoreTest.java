
package com.hdev.Storage_Service.repo;

import com.hdev.Storage_Service.config.R2Properties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.core.io.Resource;
import org.springframework.web.server.ResponseStatusException;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class R2DataStoreTest {

    private S3Client s3Client;
    private R2DataStore store;

    private final String bucket = "nexdrive-storage";

    @BeforeEach
    void setUp() {

        s3Client = mock(S3Client.class);

        R2Properties properties = new R2Properties(
                "https://example.r2.cloudflarestorage.com",
                "auto",
                bucket,
                "test-access-key",
                "test-secret-key"
        );

        store = new R2DataStore(s3Client, properties);
    }

    private S3Exception createS3Exception(int statusCode) {

        return (S3Exception) S3Exception.builder()
                .statusCode(statusCode)
                .message("Mock S3 error")
                .build();
    }

    @Test
    void uploadsObjectSuccessfully() throws Exception {

        UUID id = UUID.randomUUID();

        byte[] content = "NexDrive R2 test".getBytes();

        store.put(id, new ByteArrayInputStream(content));

        verify(s3Client).putObject(
                argThat((PutObjectRequest request) ->
                        request.bucket().equals(bucket)
                                && request.key().equals(id.toString())
                                && request.ifNoneMatch().equals("*")
                ),
                any(RequestBody.class)
        );
    }

    @Test
    void rejectsDuplicateObjectWhenR2Returns412() {

        UUID id = UUID.randomUUID();

        S3Exception exception = createS3Exception(412);

        when(s3Client.putObject(
                any(PutObjectRequest.class),
                any(RequestBody.class)
        )).thenThrow(exception);

        assertThrows(
                IOException.class,
                () -> store.put(
                        id,
                        new ByteArrayInputStream("duplicate".getBytes())
                )
        );
    }

    @Test
    void handlesConflictingUploadWhenR2Returns409() {

        UUID id = UUID.randomUUID();

        S3Exception exception = createS3Exception(409);

        when(s3Client.putObject(
                any(PutObjectRequest.class),
                any(RequestBody.class)
        )).thenThrow(exception);

        assertThrows(
                IOException.class,
                () -> store.put(
                        id,
                        new ByteArrayInputStream("conflict".getBytes())
                )
        );
    }

    @Test
    void handlesGenericUploadFailure() {

        UUID id = UUID.randomUUID();

        S3Exception exception = createS3Exception(500);

        when(s3Client.putObject(
                any(PutObjectRequest.class),
                any(RequestBody.class)
        )).thenThrow(exception);

        assertThrows(
                IOException.class,
                () -> store.put(
                        id,
                        new ByteArrayInputStream("failure".getBytes())
                )
        );
    }

    @Test
    void downloadsObjectSuccessfully() throws Exception {

        UUID id = UUID.randomUUID();

        byte[] content = "Downloaded from R2".getBytes();

        ResponseInputStream<GetObjectResponse> response =
                new ResponseInputStream<>(
                        GetObjectResponse.builder().build(),
                        AbortableInputStream.create(
                                new ByteArrayInputStream(content),
                                () -> {}
                        )
                );

        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenReturn(response);

        Resource resource = store.get(id);

        assertArrayEquals(
                content,
                resource.getInputStream().readAllBytes()
        );

        verify(s3Client).getObject(
                argThat((GetObjectRequest request) ->
                        request.bucket().equals(bucket)
                                && request.key().equals(id.toString())
                )
        );
    }

    @Test
    void returnsNotFoundWhenObjectDoesNotExist() {

        UUID id = UUID.randomUUID();

        S3Exception exception = createS3Exception(404);

        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenThrow(exception);

        ResponseStatusException thrown = assertThrows(
                ResponseStatusException.class,
                () -> store.get(id)
        );

        assertEquals(404, thrown.getStatusCode().value());
    }

    @Test
    void deletesObjectSuccessfully() throws Exception {

        UUID id = UUID.randomUUID();

        store.delete(id);

        verify(s3Client).deleteObject(
                argThat((DeleteObjectRequest request) ->
                        request.bucket().equals(bucket)
                                && request.key().equals(id.toString())
                )
        );
    }

    @Test
    void handlesDeleteFailure() {

        UUID id = UUID.randomUUID();

        S3Exception exception = createS3Exception(500);

        when(s3Client.deleteObject(any(DeleteObjectRequest.class)))
                .thenThrow(exception);

        assertThrows(
                IOException.class,
                () -> store.delete(id)
        );
    }

    @Test
    void rejectsNullIdDuringUpload() {

        assertThrows(
                ResponseStatusException.class,
                () -> store.put(
                        null,
                        new ByteArrayInputStream("test".getBytes())
                )
        );

        verifyNoInteractions(s3Client);
    }

    @Test
    void rejectsNullIdDuringDownload() {

        assertThrows(
                ResponseStatusException.class,
                () -> store.get(null)
        );

        verifyNoInteractions(s3Client);
    }

    @Test
    void rejectsNullIdDuringDelete() {

        assertThrows(
                ResponseStatusException.class,
                () -> store.delete(null)
        );

        verifyNoInteractions(s3Client);
    }
}
