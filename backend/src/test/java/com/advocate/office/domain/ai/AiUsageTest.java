package com.advocate.office.domain.ai;

import com.advocate.office.AbstractApiTest;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.common.ApiException;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.*;

class AiUsageTest extends AbstractApiTest {
    @Autowired AiUsage usage;
    @Autowired com.advocate.office.domain.auth.OfficeRepository offices;
    @Test void concurrentReservationsCannotOverrunOfficeLimit() throws Exception {
        var office = new com.advocate.office.domain.auth.Office();
        office.setId(UUID.randomUUID());
        office.setName("Fictional quota test office");
        office.setCreatedAt(java.time.LocalDateTime.now());
        offices.save(office);
        var account = authService.createUser(office.getId(), "Test advocate", "quota@example.test", "fictional-password", "ADVOCATE");
        var user = new CurrentUser(account.getId(), office.getId(), account.getEmail(), account.getRole());
        var route = new AiRoute("ollama", "fixture", URI.create("http://127.0.0.1"), "", 500);
        var gate = new CountDownLatch(1);
        Callable<Boolean> submit = () -> {
            gate.await();
            try { usage.reserve(user, UUID.randomUUID(), 0, "DRAFT", route, 300); return true; }
            catch(ApiException ex) { assertThat(ex.code()).isEqualTo("ai_office_quota"); return false; }
        };
        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(submit);
            var second = executor.submit(submit);
            gate.countDown();
            assertThat(java.util.List.of(first.get(), second.get())).containsExactlyInAnyOrder(true,false);
        } finally { executor.shutdownNow(); }
    }
}
