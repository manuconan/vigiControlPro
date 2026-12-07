package com.manuel.vigicontrol.support;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * PostgreSQL real embebido, compartido por todos los tests de la ejecución.
 * Así los tests prueban las mismas migraciones Flyway y el mismo SQL que
 * producción, sin necesitar Docker ni un PostgreSQL instalado.
 */
public final class TestPostgres {

    private static final EmbeddedPostgres INSTANCE = start();

    private TestPostgres() {
    }

    public static EmbeddedPostgres get() {
        return INSTANCE;
    }

    public static String jdbcUrl(String database) {
        return INSTANCE.getJdbcUrl("postgres", database);
    }

    private static EmbeddedPostgres start() {
        try {
            EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    pg.close();
                } catch (IOException ignored) {
                    // la JVM está terminando
                }
            }));
            return pg;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo arrancar PostgreSQL embebido", e);
        }
    }
}
