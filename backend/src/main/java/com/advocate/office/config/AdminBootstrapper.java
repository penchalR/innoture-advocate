package com.advocate.office.config;

import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.auth.UserRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Initialize the Flyway placeholder once, preserving subsequent password changes. */
@Component
@org.springframework.context.annotation.Profile({"gcp", "test"})
public class AdminBootstrapper implements ApplicationRunner {

    public static final UUID OFFICE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    public static final UUID ADMIN_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapper.class);
    private static final String PLACEHOLDER = "BOOTSTRAP";

    @Value("${app.bootstrap.email:admin@demo.in}")
    private String email;

    @Value("${app.bootstrap.password:admin123}")
    private String password;

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public AdminBootstrapper(UserRepository users, PasswordEncoder encoder,
                             org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.users = users;
        this.encoder = encoder;
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        users.findById(ADMIN_ID).filter(u -> PLACEHOLDER.equals(u.getPasswordHash())
                        || u.getPasswordHash() == null || u.getPasswordHash().length() < 20)
                .ifPresent(u -> {
                    User admin = u;
                    String hashed = encoder.encode(password);
                    admin.setEmail(email);
                    admin.setPasswordHash(hashed);
                    admin.setUpdatedAt(LocalDateTime.now());
                    users.save(admin);
                    jdbc.update("""
                            UPDATE user_identities
                               SET email = lower(?), password_hash = ?, updated_at = now()
                             WHERE id = (SELECT identity_id FROM office_memberships WHERE legacy_user_id = ?)
                            """, email, hashed, ADMIN_ID);
                    log.info("Bootstrap admin password hash installed");
                });
    }
}
