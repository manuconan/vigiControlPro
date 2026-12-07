package com.manuel.vigicontrol;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.boot.SpringApplication;

/**
 * Arranque de desarrollo SIN Docker ni PostgreSQL instalado:
 * levanta un PostgreSQL embebido (datos en memoria, se pierden al parar),
 * aplica las migraciones Flyway y carga datos de demostración.
 *
 * <pre>
 *   ./mvnw spring-boot:test-run
 * </pre>
 *
 * Usuarios de demo: admin / Admin12345, supervisor / Supervisor123,
 * vigilante1 / Vigilante123, vigilante2 / Vigilante123
 */
public class DevApplication {

    public static void main(String[] args) throws Exception {
        EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                pg.close();
            } catch (Exception ignored) {
                // cerrando
            }
        }));

        // Las propiedades del sistema tienen prioridad sobre application-local.properties
        System.setProperty("spring.datasource.url", pg.getJdbcUrl("postgres", "postgres"));
        System.setProperty("spring.datasource.username", "postgres");
        System.setProperty("spring.datasource.password", "");
        System.setProperty("app.admin.username", "admin");
        System.setProperty("app.admin.password", "Admin12345");
        if (System.getProperty("jwt.secret") == null && System.getenv("JWT_SECRET") == null) {
            System.setProperty("jwt.secret", "secreto-solo-para-desarrollo-local-0123456789abcdef");
        }

        SpringApplication app = new SpringApplication(VigicontrolApplication.class);
        app.setAdditionalProfiles("demo");
        app.run(args);
    }
}
