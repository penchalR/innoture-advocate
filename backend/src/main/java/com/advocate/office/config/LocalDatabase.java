package com.advocate.office.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

/** Local startup never discovers cloud credentials or chooses a remote database. */
@Configuration
@Profile("!gcp & !test")
public class LocalDatabase {
    @Bean
    HikariDataSource localDataSource(Environment environment) {
        String url = environment.getProperty("LOCAL_DB_URL");
        String user = environment.getProperty("LOCAL_DB_USERNAME");
        String password = environment.getProperty("LOCAL_DB_PASSWORD");
        validate(url, user, password);
        if (environment.containsProperty("spring.flyway.url")) {
            throw new IllegalStateException("Local Flyway must use LOCAL_DB_URL through the application datasource. Remove spring.flyway.url.");
        }
        HikariDataSource pool = new HikariDataSource();
        pool.setJdbcUrl(url);
        pool.setUsername(user);
        pool.setPassword(password);
        pool.setMaximumPoolSize(4);
        pool.setMinimumIdle(0);
        pool.setIdleTimeout(60000);
        return pool;
    }

    static void validate(String url, String user, String password) {
        if (url == null || user == null || user.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Set LOCAL_DB_URL, LOCAL_DB_USERNAME and LOCAL_DB_PASSWORD for an isolated local database. See docs/LOCAL_SETUP.md.");
        }
        // No URL options, alternate hosts or connection factories may redirect this connection.
        if (!url.matches("jdbc:postgresql://127\\.0\\.0\\.1:[0-9]{1,5}/advocate_local")) {
            throw new IllegalStateException("LOCAL_DB_URL must be jdbc:postgresql://127.0.0.1:<port>/advocate_local without URL options. Never tunnel a production database into this port.");
        }
    }
}
