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
    }
}
