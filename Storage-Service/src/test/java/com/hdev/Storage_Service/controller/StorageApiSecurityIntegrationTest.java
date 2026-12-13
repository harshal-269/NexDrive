package com.hdev.Storage_Service.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "nexdrive.storage.internal-token=integration-test-internal-token",
        "nexdrive.monitor.username=test-monitor",
        "nexdrive.monitor.password=test-monitor-password",
        "eureka.client.enabled=false",
        "spring.boot.admin.client.enabled=false",
        "storage.directory=./target/storage-api-security-test-objects"
})
@AutoConfigureMockMvc
class StorageApiSecurityIntegrationTest {

    private static final String INTERNAL_TOKEN = "integration-test-internal-token";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rejectsObjectUploadWithoutInternalCredentials() throws Exception {
        UUID objectId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "private.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "private storage content".getBytes()
        );

        mockMvc.perform(multipart(HttpMethod.PUT, "/internal/objects/{id}", objectId)
                        .file(file))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/internal/objects/{id}", objectId)
                        .header("X-Internal-Token", INTERNAL_TOKEN))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsObjectReadAndDeleteWithIncorrectInternalCredentials() throws Exception {
        UUID objectId = UUID.randomUUID();

        mockMvc.perform(get("/internal/objects/{id}", objectId)
                        .header("X-Internal-Token", "incorrect-token"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/internal/objects/{id}", objectId)
                        .header("X-Internal-Token", "incorrect-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validInternalCredentialsCanUploadReadAndDeleteObject() throws Exception {
        UUID objectId = UUID.randomUUID();
        byte[] content = "NexDrive internal storage integration".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "integration.txt",
                MediaType.TEXT_PLAIN_VALUE,
                content
        );

        mockMvc.perform(multipart(HttpMethod.PUT, "/internal/objects/{id}", objectId)
                        .file(file)
                        .header("X-Internal-Token", INTERNAL_TOKEN))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/internal/objects/{id}", objectId)
                        .header("X-Internal-Token", INTERNAL_TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().bytes(content));

        mockMvc.perform(delete("/internal/objects/{id}", objectId)
                        .header("X-Internal-Token", INTERNAL_TOKEN))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/internal/objects/{id}", objectId)
                        .header("X-Internal-Token", INTERNAL_TOKEN))
                .andExpect(status().isNotFound());
    }
}
