package com.example.savoriurbane;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = { "spring.datasource.url=jdbc:h2:mem:test;MODE=PostgreSQL", "recipes.import-limit=0" })
class SavoriUrbaneApplicationTests {

    @Test
    void contextLoads() {
    }
}
