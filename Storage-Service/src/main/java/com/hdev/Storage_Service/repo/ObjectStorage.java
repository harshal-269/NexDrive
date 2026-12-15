
package com.hdev.Storage_Service.repo;

import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

/**
 * Abstraction for storing and retrieving NexDrive objects.
 *
 * Implementations can use local filesystem storage
 * or cloud object storage such as Cloudflare R2.
 */
public interface ObjectStorage {

    void put(UUID id, InputStream input) throws IOException;

    Resource get(UUID id) throws IOException;

    void delete(UUID id) throws IOException;
}
