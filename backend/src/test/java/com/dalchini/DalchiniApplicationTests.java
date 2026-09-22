package com.dalchini;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class DalchiniApplicationTests {

    @Test
    void contextLoads() {
        // Verifies Spring ApplicationContext loads, all JPA mappings & repositories are valid
    }
}
