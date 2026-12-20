package com.advocate.office.config;

import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Keep local runs on the shared development endpoint, including the old dev profile. */
@Configuration
@Profile("!gcp & !test")
public class LocalDatabase {
    private static final String URL = "jdbc:postgresql://ep-curly-tooth-bihzfzfd.c-5.ap-southeast-1.aws.neon.tech:5432/neondb"
            + "?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory";

    @Bean
    HikariDataSource localDataSource() throws IOException, InterruptedException {
        HikariDataSource pool = new HikariDataSource();
        pool.setJdbcUrl(URL);
        pool.setUsername(secret("advocate-db-user"));
        pool.setPassword(secret("advocate-db-password"));
        pool.setMaximumPoolSize(4);
        pool.setMinimumIdle(0);
        pool.setIdleTimeout(60000);
        return pool;
    }

    private String secret(String name) throws IOException, InterruptedException {
        Process command = new ProcessBuilder("gcloud", "--quiet", "--project=innoture-advocate-dev",
                "secrets", "versions", "access", "latest", "--secret=" + name)
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try {
            if (!command.waitFor(30, TimeUnit.SECONDS) || command.exitValue() != 0) {
                throw new IOException("Cannot read " + name + ". Check gcloud auth login and Secret Manager access.");
            }
            String value = new String(command.getInputStream().readAllBytes(), StandardCharsets.UTF_8).stripTrailing();
            if (value.isBlank()) throw new IOException("Empty secret " + name);
            return value;
        } finally {
            command.destroy();
        }
    }
}
