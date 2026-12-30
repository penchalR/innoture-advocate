package com.advocate.office.domain.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;

class ChatCompletionsProviderTest {
    HttpServer server;
    AiRoute route;
    final ObjectMapper json = new ObjectMapper();
    final ChatCompletionsProvider provider = new ChatCompletionsProvider(json);
    final AtomicReference<String> request = new AtomicReference<>();
    final AtomicReference<String> authorization = new AtomicReference<>();

    @BeforeEach void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        route = new AiRoute("groq", "fictional-model", URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/chat"), "synthetic-key", 10000);
    }
    @AfterEach void stop() { server.stop(0); }

    private void reply(int status, String body) {
        server.createContext("/chat", exchange -> {
            request.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Retry-After", "1");
            exchange.sendResponseHeaders(status, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();
    }

    @Test void groqContractCarriesOnlyConfiguredModelAndTracksReturnedUsage() throws Exception {
        reply(200, """
            {"choices":[{"finish_reason":"stop","message":{"content":"fictional result"}}],
             "usage":{"prompt_tokens":42,"completion_tokens":9}}
            """);
        var result = provider.generate(route, "test task", "fixture", 100);
        var sent = json.readTree(request.get());
        assertThat(authorization.get()).isEqualTo("Bearer synthetic-key");
        assertThat(sent.path("max_completion_tokens").intValue()).isEqualTo(100);
        assertThat(sent.path("model").asText()).isEqualTo("fictional-model");
        assertThat(sent.path("messages").path(1).path("content").asText()).isEqualTo("fixture");
        assertThat(result).isEqualTo(new ChatProvider.Completion("fictional result", 42, 9));
    }
    @Test void truncatedContentCannotBecomeASuccessfulGeneration() {
        reply(200, "{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"partial\"}}],\"usage\":{\"prompt_tokens\":12,\"completion_tokens\":8}}");
        assertThatThrownBy(() -> provider.generate(route,"task","fixture",8)).hasMessage("ai_incomplete_response")
                .isInstanceOfSatisfying(ProviderFailure.class, e -> assertThat(e.outputTokens).isEqualTo(8));
    }
    @Test void localStructuredRequestUsesJsonModeAndBoundedReasoning() throws Exception {
        reply(200, "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"{}\"}}]}");
        AiRoute local = new AiRoute("ollama", "qwen3:4b", route.endpoint(), "", 10000);
        assertThat(provider.generateStructured(local, "schema", "fictional evidence", 3072).text()).isEqualTo("{}");
        var sent = json.readTree(request.get());
        assertThat(sent.path("response_format").path("type").asText()).isEqualTo("json_object");
        assertThat(sent.path("reasoning_effort").asText()).isEqualTo("none");
        assertThat(sent.path("max_tokens").intValue()).isEqualTo(3072);
        assertThat(authorization.get()).isNull();
    }
    @Test void exhaustedProviderQuotaPrecludesRetryEvenWithRetryAfter() {
        reply(429, "{\"error\":{\"code\":\"insufficient_quota\"}}");
        assertThatThrownBy(() -> provider.generate(route,"task","fixture",8)).isInstanceOfSatisfying(
                ProviderFailure.class, e -> assertThat(e.delayMillis).isNegative());
    }
    @Test void oversizedResponseStopsReading() {
        reply(200, "x".repeat(300_000));
        assertThatThrownBy(() -> provider.generate(route,"task","fixture",8)).isInstanceOf(java.io.IOException.class);
    }
    @Test void invalidKeyIsAnActionableConfigurationFailure() {
        reply(401, "sensitive upstream detail");
        assertThatThrownBy(() -> provider.generate(route,"task","fixture",8)).hasMessage("ai_provider_configuration");
    }
    @Test void missingModelIsReportedWithoutFallback() {
        reply(404, "missing");
        assertThatThrownBy(() -> provider.generate(route,"task","fixture",8)).hasMessage("ai_model_unavailable");
    }
}
