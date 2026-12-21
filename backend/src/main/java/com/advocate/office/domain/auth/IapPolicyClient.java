package com.advocate.office.domain.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.core.env.Environment;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class IapPolicyClient {
    private static final String RESOURCE = "https://iap.googleapis.com/v1/projects/576788547384/"
            + "iap_web/cloud_run-asia-south1/services/advocate";
    private final RestClient http;
    private final boolean cloud;

    @org.springframework.beans.factory.annotation.Autowired
    IapPolicyClient(Environment environment) {
        cloud = environment.matchesProfiles("gcp");
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        http = RestClient.builder().requestFactory(factory).build();
    }

    IapPolicyClient(RestClient http) {
        this.http = http;
        this.cloud = true;
    }

    String token() throws IOException, InterruptedException {
        if (cloud) {
            JsonNode result = http.get()
                    .uri("http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token")
                    .header("Metadata-Flavor", "Google").retrieve().body(JsonNode.class);
            if (result == null || result.path("access_token").asText("").isBlank()) {
                throw new IOException("Runtime credentials unavailable");
            }
            return result.get("access_token").asText();
        }
        Process process = new ProcessBuilder("gcloud", "--quiet", "auth", "print-access-token")
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try {
            if (!process.waitFor(10, TimeUnit.SECONDS) || process.exitValue() != 0) {
                throw new IOException("Google Cloud authentication unavailable");
            }
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        } finally {
            process.destroy();
        }
    }

    ObjectNode read(String token) {
        ObjectNode policy = http.post().uri(RESOURCE + ":getIamPolicy")
                .headers(h -> h.setBearerAuth(token)).body(Map.of("options", Map.of("requestedPolicyVersion", 3)))
                .retrieve().body(ObjectNode.class);
        if (policy == null || policy.path("etag").asText("").isBlank()) {
            throw new IllegalStateException("Missing IAP policy version");
        }
        return policy;
    }

    void write(String token, ObjectNode policy) {
        http.post().uri(RESOURCE + ":setIamPolicy").headers(h -> h.setBearerAuth(token))
                .body(Map.of("policy", policy))
                .retrieve().toBodilessEntity();
    }
}
