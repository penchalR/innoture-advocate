package com.advocate.office.domain.ai;

import com.advocate.office.AbstractApiTest;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AiEvaluationApiTest extends AbstractApiTest {
    static HttpServer server;
    static AtomicInteger calls = new AtomicInteger();
    @Autowired JdbcTemplate db;
    @DynamicPropertySource static void ai(DynamicPropertyRegistry props) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0),0);
        server.createContext("/v1/chat/completions", ex -> {
            calls.incrementAndGet();
            var request = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int status = request.contains("FIC-17") && !request.contains("user-controlled-source") ? 200 : 400;
            byte[] body = "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"synthetic test result\"}}],\"usage\":{\"prompt_tokens\":44,\"completion_tokens\":3}}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(status, body.length);
            try (var out = ex.getResponseBody()) { out.write(body); }
        });
        server.start();
        props.add("app.ai.development.provider", () -> "ollama");
        props.add("app.ai.development.model", () -> "fictional-test");
        props.add("app.ai.development.ollama-port", () -> server.getAddress().getPort());
        props.add("app.ai.development.daily-token-limit", () -> 100000);
    }
    @AfterAll static void stopProvider() { if (server != null) server.stop(0); }

    @Test void authenticatedFixtureRequestUsesCurrentOfficeAndRecordsActualUsage() throws Exception {
        var path = "/api/v1/ai/evaluations/SUMMARY";
        mockMvc.perform(post(path)).andExpect(status().isUnauthorized());
        authed(post(path), assistantToken).andExpect(status().isForbidden());
        assertThat(calls.get()).isZero();
        var response = perform(post(path), advocateToken, java.util.Map.of("source", "user-controlled-source"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sections[0]").value("synthetic test result")).andReturn();
        var operation = java.util.UUID.fromString(objectMapper.readTree(response.getResponse().getContentAsString()).get("operation").asText());
        assertThat(db.queryForObject("""
                SELECT count(*) FROM ai_attempts WHERE operation_id=? AND office_id=? AND user_id=?
                AND outcome='SUCCEEDED' AND input_tokens=44 AND output_tokens=3
                """, Integer.class, operation, OFFICE_ID, advocateUserId)).isEqualTo(1);
    }
}
