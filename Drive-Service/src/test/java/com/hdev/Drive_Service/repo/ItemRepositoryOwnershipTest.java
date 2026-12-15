
package com.hdev.Drive_Service.repo;

import com.hdev.Drive_Service.model.DriveItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class ItemRepositoryOwnershipTest {

    @Autowired
    private ItemRepository itemRepository;

    private UUID userA;
    private UUID userB;
    private DriveItem userAFolder;
    private DriveItem userBFolder;
    private DriveItem userAFile;
    private DriveItem userBFile;

    @BeforeEach
    void setUp() {
        itemRepository.deleteAll();

        userA = UUID.randomUUID();
        userB = UUID.randomUUID();

        userAFolder = itemRepository.saveAndFlush(new DriveItem(
                "A folder", userA, null, DriveItem.Kind.FOLDER, 0, null
        ));

        userBFolder = itemRepository.saveAndFlush(new DriveItem(
                "B folder", userB, null, DriveItem.Kind.FOLDER, 0, null
        ));

        userAFile = readyFile("A private.pdf", userA, userAFolder.getId(), 120);
        userBFile = readyFile("B private.pdf", userB, userBFolder.getId(), 250);
    }

    @Test
    void lookupByIdAndOwnerDoesNotReturnAnotherUsersItem() {
        assertTrue(itemRepository.findByIdAndOwnerId(userBFile.getId(), userA).isEmpty());

        assertEquals(
                userBFile.getId(),
                itemRepository.findByIdAndOwnerId(userBFile.getId(), userB)
                        .orElseThrow()
                        .getId()
        );
    }

    @Test
    void folderListingReturnsOnlyItemsOwnedByRequestedUser() {
        List<DriveItem> userAItems =
                itemRepository.findByParentIdAndOwnerIdAndStatusOrderByNameAsc(
                        userAFolder.getId(),
                        userA,
                        DriveItem.Status.READY
                );

        assertEquals(1, userAItems.size());
        assertEquals(userAFile.getId(), userAItems.get(0).getId());

        assertTrue(itemRepository
                .findByParentIdAndOwnerIdAndStatusOrderByNameAsc(
                        userBFolder.getId(),
                        userA,
                        DriveItem.Status.READY
                )
                .isEmpty());
    }

    @Test
    void parentChildExistenceCheckIsOwnerScoped() {
        assertTrue(itemRepository.existsByParentIdAndOwnerId(userAFolder.getId(), userA));
        assertFalse(itemRepository.existsByParentIdAndOwnerId(userAFolder.getId(), userB));
    }

    @Test
    void atomicLockLookupIsOwnerScoped() {
        assertEquals(
                0,
                itemRepository.acquireItemLock(userBFile.getId(), userA)
        );

        assertEquals(
                1,
                itemRepository.acquireItemLock(userBFile.getId(), userB)
        );

        assertEquals(
                userBFile.getId(),
                itemRepository.findByIdAndOwnerId(userBFile.getId(), userB)
                        .orElseThrow()
                        .getId()
        );
    }

    @Test
    void quotaAggregationCountsOnlyFilesForRequestedOwner() {
        assertEquals(
                120L,
                itemRepository.sumFileSizesByOwner(userA, DriveItem.Kind.FILE)
        );

        assertEquals(
                250L,
                itemRepository.sumFileSizesByOwner(userB, DriveItem.Kind.FILE)
        );
    }

    @Test
    void ownerScopedDeleteCannotDeleteAnotherUsersItem() {
        itemRepository.deleteByIdAndOwnerId(userBFile.getId(), userA);
        itemRepository.flush();

        assertTrue(itemRepository.findById(userBFile.getId()).isPresent());

        itemRepository.deleteByIdAndOwnerId(userBFile.getId(), userB);
        itemRepository.flush();

        assertFalse(itemRepository.findById(userBFile.getId()).isPresent());
    }

    private DriveItem readyFile(String name, UUID owner, UUID parent, long size) {
        DriveItem file = new DriveItem(
                name,
                owner,
                parent,
                DriveItem.Kind.FILE,
                size,
                "application/pdf"
        );

        file.setStatus(DriveItem.Status.READY);
        return itemRepository.saveAndFlush(file);
    }
}
