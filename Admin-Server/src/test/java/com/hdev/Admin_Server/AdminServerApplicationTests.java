package com.hdev.Admin_Server;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        // application.properties resolves these environment placeholders first.
        // Supply both deployment-style variables and resolved properties so the
        // test is independent of machine-specific credentials.
        "NEXDRIVE_ADMIN_USERNAME=test-admin",
        "NEXDRIVE_ADMIN_PASSWORD=test-admin-password",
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
