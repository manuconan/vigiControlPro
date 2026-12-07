package com.manuel.vigicontrol.desktop;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Properties;

/**
 * Carpeta de datos y configuración de la versión de escritorio.
 * <ul>
 *   <li>Windows: %LOCALAPPDATA%\VigiControlPro</li>
 *   <li>macOS / Linux: ~/.vigicontrolpro</li>
 * </ul>
 * Dentro: db/ (base de datos), logs/, config.properties.
 */
final class DesktopSettings {

    static final String ADMIN_USERNAME = "admin";
    private static final SecureRandom RANDOM = new SecureRandom();

    final Path home;
    final Path configFile;
    final Properties props = new Properties();

    private DesktopSettings(Path home) {
        this.home = home;
        this.configFile = home.resolve("config.properties");
    }

    static Path defaultHome() {
        String custom = System.getProperty("vigicontrol.home");
        if (custom != null && !custom.isBlank()) return Path.of(custom);
        String localAppData = System.getenv("LOCALAPPDATA");
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        if (windows && localAppData != null) return Path.of(localAppData, "VigiControlPro");
        return Path.of(System.getProperty("user.home"), ".vigicontrolpro");
    }

    /** Carga config.properties; en el primer arranque genera el secreto JWT y la contraseña del admin. */
    static DesktopSettings load(Path home) throws IOException {
        Files.createDirectories(home);
        DesktopSettings s = new DesktopSettings(home);
        if (Files.exists(s.configFile)) {
            try (Reader r = Files.newBufferedReader(s.configFile, StandardCharsets.UTF_8)) {
                s.props.load(r);
            }
        }
        boolean changed = false;
        if (s.props.getProperty("jwt.secret", "").length() < 32) {
            s.props.setProperty("jwt.secret", randomToken(48));
            changed = true;
        }
        if (s.props.getProperty("server.port") == null) {
            s.props.setProperty("server.port", "8082");
            changed = true;
        }
        if (s.props.getProperty("server.address") == null) {
            // Solo este ordenador. Pon 0.0.0.0 para permitir el acceso desde otros equipos de la red.
            s.props.setProperty("server.address", "127.0.0.1");
            changed = true;
        }
        if (changed) s.save();
        return s;
    }

    void save() throws IOException {
        try (Writer w = Files.newBufferedWriter(configFile, StandardCharsets.UTF_8)) {
            props.store(w, "VigiControl Pro - configuracion de la version de escritorio");
        }
    }

    Path dataDir() {
        return home.resolve("db");
    }

    Path logsDir() {
        return home.resolve("logs");
    }

    Path binariesDir() {
        return home.resolve("pgsql");
    }

    /** La base de datos todavía no se ha creado (initdb tarda más la primera vez) */
    boolean databaseMissing() {
        return !Files.exists(dataDir().resolve("PG_VERSION"));
    }

    /** Hasta que un arranque termina bien, se considera primer arranque */
    boolean isFirstRun() {
        return !Files.exists(home.resolve("initialized"));
    }

    /**
     * Contraseña del admin inicial. Se guarda hasta que el primer arranque termina bien,
     * por si se interrumpe a medias: así el siguiente intento usa la misma.
     */
    String initialAdminPassword() throws IOException {
        String password = props.getProperty("admin.initial-password");
        if (password == null) {
            password = randomPassword();
            props.setProperty("admin.initial-password", password);
            save();
        }
        return password;
    }

    /** Primer arranque completado: se olvida la contraseña inicial (ya está en la base de datos, cifrada) */
    void markInitialized() throws IOException {
        props.remove("admin.initial-password");
        save();
        Files.writeString(home.resolve("initialized"), "ok");
    }

    String jwtSecret() {
        return props.getProperty("jwt.secret");
    }

    String serverAddress() {
        return props.getProperty("server.address");
    }

    /** Puerto guardado; si está ocupado por otro programa, busca uno libre y lo guarda. */
    int resolvePort() throws IOException {
        int port = Integer.parseInt(props.getProperty("server.port").trim());
        if (!isFree(port)) {
            try (ServerSocket socket = new ServerSocket(0, 0, InetAddress.getLoopbackAddress())) {
                port = socket.getLocalPort();
            }
            props.setProperty("server.port", String.valueOf(port));
            save();
        }
        return port;
    }

    int savedPort() {
        return Integer.parseInt(props.getProperty("server.port", "8082").trim());
    }

    private static boolean isFree(int port) {
        try (ServerSocket ignored = new ServerSocket(port)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Contraseña inicial legible: 4 grupos de 4 (sin caracteres que se confundan) */
    static String randomPassword() {
        String alphabet = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) sb.append('-');
            sb.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    private static String randomToken(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
