package com.advocate.office;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.util.FileSystemUtils;

/** One private PostgreSQL cluster per test JVM. Never inherit application credentials. */
final class TestPostgres {
    static final TestPostgres INSTANCE = new TestPostgres();
    private final String password = UUID.randomUUID().toString();
    private final Path root;
    private final int port;

    private TestPostgres() {
        try {
            root = Files.createTempDirectory("advocate-pg-");
            try (ServerSocket socket = new ServerSocket(0)) {
                port = socket.getLocalPort();
            }
            Path file = Files.writeString(root.resolve("password"), password);
            run("initdb", "-D", root.resolve("data").toString(), "-U", "postgres",
                    "--auth=scram-sha-256", "--pwfile=" + file, "--encoding=UTF8", "--locale=C");
            Files.delete(file);
            run("pg_ctl", "-D", root.resolve("data").toString(), "-l", root.resolve("pg.log").toString(),
                    "-o", "-h 127.0.0.1 -p " + port + " -k ''", "-w", "start");
            Runtime.getRuntime().addShutdownHook(new Thread(this::stop));
        } catch (IOException | InterruptedException ex) {
            throw new IllegalStateException("Tests require initdb and pg_ctl on PATH", ex);
        }
    }

    void register(DynamicPropertyRegistry properties) {
        String url = "jdbc:postgresql://127.0.0.1:" + port + "/postgres";
        for (String prefix : new String[]{"spring.datasource.", "spring.flyway."}) {
            properties.add(prefix + "url", () -> url);
            properties.add(prefix + (prefix.contains("flyway") ? "user" : "username"), () -> "postgres");
            properties.add(prefix + "password", () -> password);
        }
    }

    private static void run(String... args) throws IOException, InterruptedException {
        if (new ProcessBuilder(args).inheritIO().start().waitFor() != 0) {
            throw new IOException(args[0] + " failed");
        }
    }

    private void stop() {
        try {
            run("pg_ctl", "-D", root.resolve("data").toString(), "-m", "fast", "-w", "stop");
            FileSystemUtils.deleteRecursively(root);
        } catch (Exception ex) {
            System.err.println("Check test cluster cleanup at " + root + ": " + ex);
        }
    }
}
