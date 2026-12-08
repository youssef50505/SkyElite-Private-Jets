package com.skyelite.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SkyEliteBackendApplicationTests {

    @Test
    void contextLoads() {
        // Fails if any bean, mapping or JPA entity in the application is broken.
    }
}
