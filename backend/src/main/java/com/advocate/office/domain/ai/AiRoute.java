package com.advocate.office.domain.ai;

import com.advocate.office.common.ApiException;
import java.net.URI;
import java.util.Locale;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;

record AiRoute(String provider, String model, URI endpoint, String key, int dailyLimit) {
    static String prefix(Environment env) {
        boolean production = env.acceptsProfiles(Profiles.of("gcp", "prod", "production", "staging"));
        return production ? "app.ai.production." : "app.ai.development.";
    }

    static AiRoute configured(Environment env) {
        String prefix = prefix(env);
        boolean production = prefix.equals("app.ai.production.");
        String provider = env.getProperty(prefix + "provider", "disabled").toLowerCase(Locale.ROOT);
        String model = env.getProperty(prefix + "model", "").trim();
        int limit = env.getProperty(prefix + "daily-token-limit", Integer.class, 0);
        if (!production && provider.equals("mock")) {
            return new AiRoute("mock", model.isBlank() ? "deterministic-mock-v1" : model,
                    URI.create("mock://local"), "", Math.max(1, limit));
        }
        if (model.isBlank() || limit < 1) throw unavailable();
        if (!production && provider.equals("ollama")) {
            int port = env.getProperty(prefix + "ollama-port", Integer.class, 11434);
            if (port < 1 || port > 65535 || model.toLowerCase(Locale.ROOT).contains("cloud")) throw unavailable();
            return new AiRoute(provider, model, URI.create("http://127.0.0.1:" + port + "/v1/chat/completions"), "", limit);
        }
        if (!production && provider.equals("groq") && env.getProperty(prefix + "free-account-confirmed", Boolean.class, false)) {
            return external(env, prefix, provider, model, URI.create("https://api.groq.com/openai/v1/chat/completions"), limit);
        }
        if (production && provider.equals("compatible") && env.getProperty(prefix + "approved-zero-cost", Boolean.class, false)) {
            URI uri;
            try {
                uri = URI.create(env.getProperty(prefix + "chat-endpoint", ""));
            } catch (IllegalArgumentException invalidEndpoint) {
                throw unavailable();
            }
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getQuery() != null || uri.getFragment() != null) throw unavailable();
            return external(env, prefix, provider, model, uri, limit);
        }
        throw unavailable();
    }

    static AiRoute configuredForCaseGeneration(Environment env) {
        AiRoute route = configured(env);
        if (!route.provider().equals("mock") && (!route.provider().equals("ollama")
                || !env.getProperty("app.ai.development.local-only-confirmed", Boolean.class, false))) {
            throw ApiException.forbidden("Case document generation requires confirmed local-only Ollama. External case processing requires recorded source approval.");
        }
        return route;
    }

    static void ensureJobProcessingAvailable(Environment env) {
        if (env.getProperty("app.ai.worker.enabled", Boolean.class, false)) {
            configuredForCaseGeneration(env);
            return;
        }
        if (env.acceptsProfiles(Profiles.of("test")) && prefix(env).equals("app.ai.development.")
                && env.getProperty("app.ai.worker.manual-processing", Boolean.class, false)) {
            return;
        }
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ai_worker_disabled",
                "AI generation is disabled. Configure and start an approved AI worker before submitting a new job.");
    }

    private static AiRoute external(Environment env, String prefix, String provider, String model, URI uri, int limit) {
        String key = provider.equals("groq") ? env.getProperty("GROQ_API_KEY", "") : env.getProperty(prefix + "api-key", "");
        if (key.isBlank()) throw unavailable();
        return new AiRoute(provider, model, uri, key, limit);
    }

    static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ai_configuration", "AI is unavailable with the current provider configuration.");
    }

    @Override public String toString() { return provider + "/" + model; }
}
