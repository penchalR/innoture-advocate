package com.advocate.office.config;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class LocalDatabaseTest {
    @Test void missingConfigurationFailsWithoutOpeningAConnection() {
        assertThatThrownBy(() -> LocalDatabase.validate(null, null, null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("LOCAL_DB_URL");
    }
    @Test void rejectsRemoteHostsAndConnectionOverrides() {
        for (String url : new String[]{"jdbc:postgresql://production.example:5432/advocate_local",
                "jdbc:postgresql://127.0.0.1:5432/neondb",
                "jdbc:postgresql://127.0.0.1:5432/advocate_local?socketFactory=custom"}) {
            assertThatThrownBy(() -> LocalDatabase.validate(url, "local", "secret"))
                    .isInstanceOf(IllegalStateException.class).hasMessageNotContaining("secret");
        }
    }
    @Test void acceptsExplicitLocalDatabase() {
        assertThatCode(() -> LocalDatabase.validate("jdbc:postgresql://127.0.0.1:55432/advocate_local",
                "local", "fictional-test-password")).doesNotThrowAnyException();
    }
}
