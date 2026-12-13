package com.hdev.Admin_Server;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        // Isolate the admin account from developer and deployment credentials.
        "nexdrive.admin.username=test-admin",
        "nexdrive.admin.password=test-admin-password",

        // The context-load test must not require a running Eureka server.
        "EUREKA_USERNAME=test-registry",
        "EUREKA_PASSWORD=test-registry-password",
        "eureka.client.enabled=false",
        "eureka.client.register-with-eureka=false",
        "eureka.client.fetch-registry=false",
        "spring.boot.admin.discovery.enabled=false"
})
class AdminServerApplicationTests {

    @Test
    void contextLoads() {
    }

}
