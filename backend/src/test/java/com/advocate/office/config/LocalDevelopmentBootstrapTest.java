package com.advocate.office.config;

import com.advocate.office.AbstractApiTest;
import com.advocate.office.domain.auth.IdentityService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.*;

class LocalDevelopmentBootstrapTest extends AbstractApiTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired Environment env;
    @Autowired PlatformTransactionManager transactions;
    @Autowired IdentityService identities;

    @Test void provisionsTwoOfficesAndNeverOverwritesExistingFixtures() {
        var service = new LocalDevelopmentBootstrap(jdbc, encoder, env);
        var transaction = new TransactionTemplate(transactions);
        String password = "fictional-local-password-2026";
        transaction.executeWithoutResult(status -> service.seed(password));
        UUID officeA = LocalDevelopmentBootstrap.id("office/a");
        UUID officeB = LocalDevelopmentBootstrap.id("office/b");
        var selected = identities.login(LocalDevelopmentBootstrap.ADMIN_EMAIL, password, null);
        assertThat(selected.officeSelectionRequired()).isTrue();
        assertThat(selected.memberships()).extracting(IdentityService.MembershipView::officeId)
                .containsExactlyInAnyOrder(officeA, officeB);
        assertThat(identities.selectOffice(selected.selectionToken(), officeB).officeId()).isEqualTo(officeB);
        String newTitle = "Fictional edited case";
        jdbc.update("UPDATE cases SET title=? WHERE id=?",newTitle,LocalDevelopmentBootstrap.id("a/1/case"));
        transaction.executeWithoutResult(status -> service.seed(password));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM cases WHERE office_id=?", Integer.class, officeA)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT title FROM cases WHERE id=?", String.class, LocalDevelopmentBootstrap.id("a/1/case")))
                .isEqualTo(newTitle);
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> service.seed("another-fictional-password")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(identities.login(LocalDevelopmentBootstrap.ADMIN_EMAIL,password,officeA).officeId()).isEqualTo(officeA);

        UUID platform = LocalDevelopmentBootstrap.id("user/platform/admin");
        jdbc.update("UPDATE users SET active=false, role='ADVOCATE' WHERE id=?", platform);
        jdbc.update("UPDATE office_memberships SET active=false, role='ADVOCATE', token_version=token_version+1 WHERE id=?", platform);
        String platformHash = jdbc.queryForObject("SELECT password_hash FROM users WHERE id=?", String.class, platform);
        transaction.executeWithoutResult(status -> service.seed(password));
        assertThat(jdbc.queryForObject("SELECT active FROM users WHERE id=?", Boolean.class, platform)).isFalse();
        int previousVersion = jdbc.queryForObject("SELECT token_version FROM office_memberships WHERE id=?", Integer.class, platform);
        var restoreEnv = new org.springframework.mock.env.MockEnvironment()
                .withProperty("app.local-bootstrap.restore-platform-admin", "true");
        var restore = new LocalDevelopmentBootstrap(jdbc, encoder, restoreEnv);
        transaction.executeWithoutResult(status -> restore.seed(password));
        transaction.executeWithoutResult(status -> restore.seed(password));
        assertThat(jdbc.queryForObject("SELECT active FROM users WHERE id=?", Boolean.class, platform)).isTrue();
        assertThat(jdbc.queryForObject("SELECT role FROM users WHERE id=?", String.class, platform)).isEqualTo("ADMIN");
        assertThat(jdbc.queryForObject("SELECT token_version FROM office_memberships WHERE id=?", Integer.class, platform)).isEqualTo(previousVersion + 1);
        assertThat(jdbc.queryForObject("SELECT password_hash FROM users WHERE id=?", String.class, platform)).isEqualTo(platformHash);
        assertThat(identities.login(LocalDevelopmentBootstrap.PLATFORM_EMAIL, password, null).officeId()).isEqualTo(AdminBootstrapper.OFFICE_ID);
    }
}
