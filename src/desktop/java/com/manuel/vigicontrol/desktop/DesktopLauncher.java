package com.manuel.vigicontrol.desktop;

import com.manuel.vigicontrol.VigicontrolApplication;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URI;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * Punto de entrada de la versión de escritorio (un solo ejecutable, sin instalar nada):
 * <ol>
 *   <li>Arranca un PostgreSQL integrado con los datos en la carpeta del usuario.</li>
 *   <li>Arranca la aplicación Spring Boot, que además sirve la interfaz web.</li>
 *   <li>Muestra una pequeña ventana de control y abre el navegador.</li>
 * </ol>
 */
public final class DesktopLauncher {

    private static volatile ConfigurableApplicationContext context;
    private static volatile EmbeddedPostgres postgres;
    private static volatile boolean stopping;
    /**
     * Bloqueo de instancia única. Tiene que quedar referenciado durante toda la vida del proceso:
     * si solo viviera en una variable local, el recolector de basura cerraría el canal y
     * liberaría el bloqueo (y una segunda instancia pararía la base de datos de la primera).
     */
    private static FileLock instanceLock;

    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        boolean gui = !GraphicsEnvironment.isHeadless() && !Boolean.getBoolean("vigicontrol.console");
        DesktopWindow window = gui ? DesktopWindow.open(DesktopLauncher::stopAndExit) : null;
        Status status = new Status(window);

        try {
            DesktopSettings settings = DesktopSettings.load(DesktopSettings.defaultHome());

            // Una sola instancia: si ya está en marcha, abre el navegador y termina
            if (!acquireSingleInstanceLock(settings.home)) {
                String url = "http://localhost:" + settings.savedPort();
                openBrowser(url);
                status.alreadyRunning(url);
                return;
            }

            Files.createDirectories(settings.logsDir());
            System.setProperty("logging.file.name", settings.logsDir().resolve("vigicontrol.log").toString());

            boolean firstRun = settings.isFirstRun();
            status.step(settings.databaseMissing() ? "Preparando la base de datos (solo la primera vez, puede tardar un minuto)…"
                    : "Iniciando la base de datos…");
            stopOrphanPostgres(settings);
            postgres = EmbeddedPostgres.builder()
                    .setDataDirectory(settings.dataDir())
                    .setCleanDataDirectory(false)
                    .setOverrideWorkingDirectory(settings.binariesDir().toFile())
                    .setPgBinaryResolver(new BundledPgBinaryResolver())
                    .setPGStartupWait(Duration.ofSeconds(90))
                    .start();

            status.step("Iniciando VigiControl Pro…");
            int port = settings.resolvePort();
            String adminPassword = firstRun ? settings.initialAdminPassword() : "";

            System.setProperty("spring.datasource.url", postgres.getJdbcUrl("postgres", "postgres"));
            System.setProperty("spring.datasource.username", "postgres");
            System.setProperty("spring.datasource.password", "");
            System.setProperty("jwt.secret", settings.jwtSecret());
            System.setProperty("server.port", String.valueOf(port));
            System.setProperty("server.address", settings.serverAddress());
            System.setProperty("app.admin.username", DesktopSettings.ADMIN_USERNAME);
            System.setProperty("app.admin.password", adminPassword);
            System.setProperty("app.cors.allowed-origins", "http://localhost:" + port);

            SpringApplication app = new SpringApplication(VigicontrolApplication.class);
            app.setHeadless(false); // Spring pone headless=true por defecto y no habría ventana
            app.setAdditionalProfiles("desktop");
            context = app.run(args);

            Runtime.getRuntime().addShutdownHook(new Thread(DesktopLauncher::stopQuietly, "vigicontrol-shutdown"));

            String url = "http://localhost:" + port;
            if (firstRun) {
                writeFirstAccessFile(settings, adminPassword, url);
                settings.markInitialized();
            }
            status.ready(url, firstRun ? adminPassword : null, settings.home);
            openBrowser(url);
        } catch (Throwable e) {
            status.failed(e);
            stopQuietly();
            if (window == null) System.exit(1);
        }
    }

    /** Botón "Detener y salir" o cierre de la ventana */
    static void stopAndExit() {
        new Thread(() -> {
            stopQuietly();
            System.exit(0);
        }, "vigicontrol-stop").start();
    }

    private static synchronized void stopQuietly() {
        if (stopping) return;
        stopping = true;
        try {
            if (context != null) context.close();
        } catch (Exception ignored) {
            // cerrando
        }
        try {
            if (postgres != null) postgres.close();
        } catch (Exception ignored) {
            // cerrando
        }
    }

    private static boolean acquireSingleInstanceLock(Path home) throws IOException {
        FileChannel channel = FileChannel.open(home.resolve("app.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            FileLock lock = channel.tryLock();
            if (lock == null) {
                channel.close();
                return false;
            }
            instanceLock = lock; // el canal queda abierto (y bloqueado) mientras viva el proceso
            return true;
        } catch (OverlappingFileLockException e) {
            channel.close();
            return false;
        }
    }

    /**
     * Si la aplicación se cerró de golpe (apagón, Administrador de tareas), PostgreSQL puede
     * seguir en marcha con la base de datos bloqueada. Se detiene antes de arrancar.
     */
    private static void stopOrphanPostgres(DesktopSettings settings) {
        Path pid = settings.dataDir().resolve("postmaster.pid");
        if (!Files.exists(pid) || !Files.isDirectory(settings.binariesDir())) return;
        try (DirectoryStream<Path> dirs = Files.newDirectoryStream(settings.binariesDir(), "PG-*")) {
            for (Path dir : dirs) {
                Path pgCtl = dir.resolve("bin").resolve(isWindows() ? "pg_ctl.exe" : "pg_ctl");
                if (!Files.exists(pgCtl)) continue;
                Process p = new ProcessBuilder(pgCtl.toString(), "stop", "-D", settings.dataDir().toString(), "-m", "fast", "-w")
                        .redirectErrorStream(true)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .start();
                p.waitFor(30, TimeUnit.SECONDS);
            }
        } catch (Exception ignored) {
            // si no se puede, el arranque normal informará del error
        }
    }

    private static void writeFirstAccessFile(DesktopSettings settings, String password, String url) {
        String text = """
                VigiControl Pro - primer acceso (%s)

                Dirección:  %s
                Usuario:    %s
                Contraseña: %s

                Cambia la contraseña en Usuarios > Editar en cuanto entres
                y borra después este archivo.
                """.formatted(LocalDateTime.now().withNano(0), url, DesktopSettings.ADMIN_USERNAME, password);
        try {
            Files.writeString(settings.home.resolve("PRIMER-ACCESO.txt"), text, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // la contraseña se muestra igualmente en la ventana
        }
    }

    static void openBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            } else if (isWindows()) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            }
        } catch (Exception ignored) {
            // el usuario puede abrirlo con el botón de la ventana
        }
    }

    static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    /** Envía el progreso a la ventana o, sin entorno gráfico, a la consola */
    private record Status(DesktopWindow window) {
        void step(String message) {
            if (window != null) window.showStep(message);
            else System.out.println(message);
        }

        void ready(String url, String adminPassword, Path home) {
            if (window != null) {
                window.showReady(url, adminPassword, home);
            } else {
                System.out.println("VigiControl Pro en marcha: " + url);
                if (adminPassword != null) {
                    System.out.println("Primer acceso -> usuario: admin / contraseña: " + adminPassword);
                }
            }
        }

        void alreadyRunning(String url) {
            if (window != null) window.showAlreadyRunning(url);
            else System.out.println("VigiControl Pro ya está en marcha: " + url);
        }

        void failed(Throwable e) {
            e.printStackTrace();
            if (window != null) window.showError(e);
        }
    }
}
