package com.hdev.Storage_Service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "nexdrive.storage.internal-token=test-only-storage-token",
        "nexdrive.monitor.username=test-monitor",
        "nexdrive.monitor.password=test-monitor-password",
        "eureka.username=test-eureka",
        "eureka.password=test-eureka-password",
        "eureka.client.enabled=false",
        "spring.boot.admin.client.enabled=false",
        "storage.directory=./target/test-storage-objects"
})
class StorageServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
