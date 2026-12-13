package com.hdev.Service_Registry;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        // Supply isolated credentials so the context-load test never depends
        // on developer-specific environment variables.
        "nexdrive.registry.username=test-registry",
        "nexdrive.registry.password=test-registry-password"
})
class ServiceRegistryApplicationTests {

    @Test
    void contextLoads() {
    }

}
