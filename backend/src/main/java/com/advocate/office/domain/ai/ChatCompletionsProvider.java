package com.advocate.office.domain.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.http.*;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class ChatCompletionsProvider implements ChatProvider {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final ObjectMapper json;
    ChatCompletionsProvider(ObjectMapper json) { this.json = json; }

    public Completion generate(AiRoute route, String instructions, String source, int outputLimit)
            throws IOException, InterruptedException, ProviderFailure {
        return generate(route, instructions, source, outputLimit, false);
    }

    @Override
    public Completion generateStructured(AiRoute route, String instructions, String source, int outputLimit)
            throws IOException, InterruptedException, ProviderFailure {
        return generate(route, instructions, source, outputLimit, true);
    }

    private Completion generate(AiRoute route, String instructions, String source, int outputLimit, boolean structured)
            throws IOException, InterruptedException, ProviderFailure {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", route.model());
        body.put("stream", false);
        body.put(route.provider().equals("groq") ? "max_completion_tokens" : "max_tokens", outputLimit);
        body.put("messages", List.of(Map.of("role", "system", "content", instructions), Map.of("role", "user", "content", source)));
        if (structured && route.provider().equals("ollama")) {
            body.put("response_format", Map.of("type", "json_object"));
            body.put("reasoning_effort", "none");
            body.put("temperature", 0);
        }
        var builder = HttpRequest.newBuilder(route.endpoint()).timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (!route.key().isEmpty()) builder.header("Authorization", "Bearer " + route.key());
        var response = send(builder.build());
        int status = response.statusCode();
        if (status == 401 || status == 403)
            throw new ProviderFailure("ai_provider_configuration", HttpStatus.SERVICE_UNAVAILABLE, -1);
        if (status == 404)
            throw new ProviderFailure("ai_model_unavailable", HttpStatus.SERVICE_UNAVAILABLE, -1);
        if (status == 429) {
            // Retry only a provider-declared short rate-limit interval. Unknown quota failures stop.
            long delay = response.headers().firstValue("Retry-After")
                    .filter(v -> v.matches("[0-2]")).map(v -> Long.parseLong(v) * 1000).orElse(-1L);
            String code = "";
            try { code = json.readTree(response.body()).path("error").path("code").asText(); }
            catch (IOException ignored) { /* No structured transient error. */ }
            if (!code.equals("rate_limit_exceeded")) delay = -1;
            throw new ProviderFailure("ai_provider_limit", HttpStatus.TOO_MANY_REQUESTS, delay);
        }
        if (status == 503) throw new ProviderFailure("ai_provider_unavailable", HttpStatus.SERVICE_UNAVAILABLE,
                response.headers().firstValue("Retry-After").map(v -> v.matches("[0-2]") ? Long.parseLong(v)*1000 : -1L).orElse(150L));
        if (status != 200) throw new ProviderFailure("ai_provider_rejected", HttpStatus.BAD_GATEWAY, -1);
        JsonNode result;
        try {
            result = json.readTree(response.body());
        } catch (IOException invalidJson) {
            throw new ProviderFailure("ai_invalid_response", HttpStatus.BAD_GATEWAY, -1);
        }
        if (result == null) throw new ProviderFailure("ai_invalid_response", HttpStatus.BAD_GATEWAY, -1);
        var choice = result.path("choices").path(0);
        var content = choice.path("message").path("content");
        Integer input = count(result, "prompt_tokens");
        Integer output = count(result, "completion_tokens");
        if (!choice.path("finish_reason").asText().equals("stop") || !content.isTextual() || content.asText().isBlank()) {
            throw new ProviderFailure("ai_incomplete_response", HttpStatus.BAD_GATEWAY, -1, input, output);
        }
        return new Completion(content.asText(), input, output);
    }

    private static Integer count(JsonNode result, String field) {
        var value = result.path("usage").path(field);
        return value.isIntegralNumber() && value.canConvertToInt() && value.intValue() >= 0 ? value.intValue() : null;
    }

    private HttpResponse<byte[]> send(HttpRequest request) throws IOException, InterruptedException {
        var pending = client.sendAsync(request, info -> new BoundedBody(256 * 1024));
        try {
            return pending.get(90, TimeUnit.SECONDS);
        } catch (TimeoutException | ExecutionException failure) {
            throw new IOException("AI response unavailable", failure);
        } finally {
            if (!pending.isDone()) pending.cancel(true);
        }
    }

}
