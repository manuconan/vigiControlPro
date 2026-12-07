package com.manuel.vigicontrol.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

/**
 * Base de los tests de integración: arranca la aplicación completa contra
 * el PostgreSQL embebido. Flyway crea el esquema y Hibernate lo valida.
 */
@SpringBootTest
@TestPropertySource(locations = "classpath:application-test.properties")
public abstract class IntegrationTest {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> TestPostgres.jdbcUrl("postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
    }
}
