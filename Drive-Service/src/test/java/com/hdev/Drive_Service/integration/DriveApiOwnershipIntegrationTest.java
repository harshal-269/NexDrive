package com.hdev.Drive_Service.integration;

import com.hdev.Drive_Service.client.StorageClient;
import com.hdev.Drive_Service.model.DriveItem;
import com.hdev.Drive_Service.repo.ItemRepository;
import com.hdev.Drive_Service.repo.StorageQuotaLockRepository;
import com.hdev.Drive_Service.service.ItemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.security.interfaces.RSAPublicKey;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:nexdrive-integration;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.boot.admin.client.enabled=false",
        "nexdrive.monitor.username=test-monitor",
        "nexdrive.monitor.password=test-monitor-password",
        "nexdrive.jwt.issuer=nexdrive",
        "nexdrive.jwt.audience=nexdrive-drive",
        "nexdrive.jwt.public-key-path=unused-test-key.pem",
        "drive.storage.internal-token=test-storage-token",
        "drive.storage.url=http://localhost:8092",
        "nexdrive.storage.quota-bytes=524288000"
})
@AutoConfigureMockMvc
class DriveApiOwnershipIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ItemService itemService;

    @Autowired
    private StorageQuotaLockRepository quotaLockRepository;

    @MockitoBean
    private StorageClient storageClient;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RSAPublicKey jwtPublicKey;

    private UUID userA;
    private UUID userB;

    @BeforeEach
    void setUp() {
        itemRepository.deleteAll();
        if (!quotaLockRepository.existsById(1)) {
            quotaLockRepository.saveAndFlush(
                    new com.hdev.Drive_Service.model.StorageQuotaLock(
                            1, "SERIALIZE_STORAGE_QUOTA_RESERVATIONS"
                    )
            );
        }
        reset(storageClient);
        userA = UUID.randomUUID();
        userB = UUID.randomUUID();
    }

    @Test
    void folderCreatedByOneUserIsNotVisibleToAnotherUser() throws Exception {
        String folderJson = mockMvc.perform(post("/api/folders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"private-folder"}
                                """)
                        .with(jwt().jwt(token -> token.subject(userA.toString()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(userA.toString()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID createdFolderId = UUID.fromString(
                com.fasterxml.jackson.databind.json.JsonMapper.builder()
                        .build()
                        .readTree(folderJson)
                        .get("id")
                        .asText()
        );

        mockMvc.perform(get("/api/items")
                        .with(jwt().jwt(token -> token.subject(userB.toString()))))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/items")
                        .param("parentId", createdFolderId.toString())
                        .with(jwt().jwt(token -> token.subject(userB.toString()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void userCannotDownloadOrDeleteAnotherUsersFile() throws Exception {
        DriveItem file = itemService.create(
                "private.txt",
                userA,
                null,
                DriveItem.Kind.FILE,
                12,
                "text/plain"
        );
        itemService.ready(file.getId(), userA);

        mockMvc.perform(get("/api/files/download/{id}", file.getId())
                        .with(jwt().jwt(token -> token.subject(userB.toString()))))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/items/{id}", file.getId())
                        .with(jwt().jwt(token -> token.subject(userB.toString()))))
                .andExpect(status().isNotFound());

        verifyNoInteractions(storageClient);
        org.assertj.core.api.Assertions.assertThat(
                itemRepository.findByIdAndOwnerId(file.getId(), userA)
        ).isPresent();
    }

    @Test
    void anotherUserCannotCreateFolderOrUploadInsidePrivateFolder() throws Exception {
        DriveItem privateFolder = itemService.create(
                "user-a-private-folder",
                userA,
                null,
                DriveItem.Kind.FOLDER,
                0,
                null
        );

        mockMvc.perform(post("/api/folders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"unauthorized-child","parentId":"%s"}
                                """.formatted(privateFolder.getId()))
                        .with(jwt().jwt(token -> token.subject(userB.toString()))))
                .andExpect(status().isNotFound());

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "unauthorized.txt",
                "text/plain",
                "must not be stored".getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/files")
                        .file(file)
                        .param("parentId", privateFolder.getId().toString())
                        .with(jwt().jwt(token -> token.subject(userB.toString()))))
                .andExpect(status().isNotFound());

        org.assertj.core.api.Assertions.assertThat(
                itemRepository.findByParentIdAndOwnerIdAndStatusOrderByNameAsc(
                        privateFolder.getId(), userA, DriveItem.Status.READY
                )
        ).isEmpty();

        org.assertj.core.api.Assertions.assertThat(
                itemRepository.findByParentIdAndOwnerIdAndStatusOrderByNameAsc(
                        privateFolder.getId(), userB, DriveItem.Status.READY
                )
        ).isEmpty();

        verifyNoInteractions(storageClient);
    }

    @Test
    void ownerCannotDeleteNonEmptyFolder() throws Exception {
        DriveItem folder = itemService.create(
                "folder-with-content",
                userA,
                null,
                DriveItem.Kind.FOLDER,
                0,
                null
        );
        DriveItem child = itemService.create(
                "inside.txt",
                userA,
                folder.getId(),
                DriveItem.Kind.FILE,
                5,
                "text/plain"
        );
        itemService.ready(child.getId(), userA);

        mockMvc.perform(delete("/api/items/{id}", folder.getId())
                        .with(jwt().jwt(token -> token.subject(userA.toString()))))
                .andExpect(status().isNoContent());

        org.assertj.core.api.Assertions.assertThat(
                itemRepository.findByIdAndOwnerId(folder.getId(), userA)
        ).get().extracting(DriveItem::getStatus)
                .isEqualTo(DriveItem.Status.TRASHED);
        org.assertj.core.api.Assertions.assertThat(
                itemRepository.findByIdAndOwnerId(child.getId(), userA)
        ).get().extracting(DriveItem::getStatus)
                .isEqualTo(DriveItem.Status.TRASHED);

        verifyNoInteractions(storageClient);
    }

    @Test
    void ownerCanMoveItemToBinAndRestoreIt() throws Exception {
        DriveItem file = itemService.create(
                "recoverable.txt",
                userA,
                null,
                DriveItem.Kind.FILE,
                12,
                "text/plain"
        );
        itemService.ready(file.getId(), userA);

        mockMvc.perform(delete("/api/items/{id}", file.getId())
                        .with(jwt().jwt(token -> token.subject(userA.toString()))))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/bin")
                        .with(jwt().jwt(token -> token.subject(userA.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(file.getId().toString()))
                .andExpect(jsonPath("$[0].status").value("TRASHED"));

        mockMvc.perform(post("/api/bin/{id}/restore", file.getId())
                        .with(jwt().jwt(token -> token.subject(userA.toString()))))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/items")
                        .with(jwt().jwt(token -> token.subject(userA.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("recoverable.txt"));

        verifyNoInteractions(storageClient);
    }

    @Test
    void ownerCanPermanentlyDeleteAnActiveFile() throws Exception {
        DriveItem file = itemService.create(
                "permanent.txt",
                userA,
                null,
                DriveItem.Kind.FILE,
                12,
                "text/plain"
        );
        itemService.ready(file.getId(), userA);

        mockMvc.perform(delete("/api/items/{id}/permanent", file.getId())
                        .with(jwt().jwt(token -> token.subject(userA.toString()))))
                .andExpect(status().isNoContent());

        org.assertj.core.api.Assertions.assertThat(
                itemRepository.findByIdAndOwnerId(file.getId(), userA)
        ).isEmpty();
        verify(storageClient).delete(file.getId());
    }

    @Test
    void uploadPersistsReadyMetadataForAuthenticatedOwner() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "integration.txt",
                "text/plain",
                "integration test".getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );

        // Unstubbed void methods on a Mockito mock do nothing by default.
        mockMvc.perform(multipart("/api/files")
                        .file(file)
                        .with(jwt().jwt(token -> token.subject(userA.toString()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(userA.toString()))
                .andExpect(jsonPath("$.name").value("integration.txt"))
                .andExpect(jsonPath("$.status").value("READY"));

        verify(storageClient, times(1)).put(any(UUID.class), any());
        org.assertj.core.api.Assertions.assertThat(
                itemRepository.findByParentIdAndOwnerIdAndStatusOrderByNameAsc(
                        null, userA, DriveItem.Status.READY
                )
        ).hasSize(1);
    }
}
