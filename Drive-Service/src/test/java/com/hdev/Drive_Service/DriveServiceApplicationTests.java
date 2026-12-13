package com.hdev.Drive_Service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:drive-service-context-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "drive.storage.internal-token=test-only-storage-token",
        "nexdrive.monitor.username=test-monitor",
        "nexdrive.monitor.password=test-monitor-password",
        "eureka.client.enabled=false",
        "spring.boot.admin.client.enabled=false"
})
class DriveServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
