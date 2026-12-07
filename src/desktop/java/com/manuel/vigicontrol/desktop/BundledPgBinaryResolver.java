package com.manuel.vigicontrol.desktop;

import io.zonky.test.db.postgres.embedded.DefaultPostgresBinaryResolver;
import io.zonky.test.db.postgres.embedded.PgBinaryResolver;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/**
 * Busca primero los binarios de PostgreSQL preparados por el script de empaquetado
 * (resources/desktop/postgres-windows-x86_64.txz). En Windows esa copia incluye las DLL
 * de Visual C++ que necesita PostgreSQL, para que funcione en equipos que no las tienen.
 * Si no está, usa los binarios estándar de la librería.
 */
class BundledPgBinaryResolver implements PgBinaryResolver {

    @Override
    public InputStream getPgBinary(String system, String machineHardware) throws IOException {
        String name = String.format("/desktop/postgres-%s-%s.txz", system.toLowerCase(Locale.ROOT), machineHardware);
        InputStream bundled = BundledPgBinaryResolver.class.getResourceAsStream(name);
        return bundled != null ? bundled : DefaultPostgresBinaryResolver.INSTANCE.getPgBinary(system, machineHardware);
    }
}
