package com.advocate.office.domain.onboarding;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

@Configuration
class EmailDeliveryConfiguration {
    @Bean
    EmailDeliveryService emailDeliveryService(Environment env) {
        String host = value(env, "app.email.smtp.host", "SMTP_HOST", "").trim();
        if (host.isEmpty()) return new FallbackEmailDeliveryService(env);
        String baseUrl = value(env, "app.public-base-url", "APP_PUBLIC_BASE_URL", "http://localhost:8081");
        if (env.acceptsProfiles(Profiles.of("gcp", "prod", "production", "staging"))) {
            try {
                var uri = java.net.URI.create(baseUrl);
                if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                        || uri.getQuery() != null || uri.getFragment() != null)
                    return new FallbackEmailDeliveryService(env, "Set APP_PUBLIC_BASE_URL to the public HTTPS app URL");
            } catch (IllegalArgumentException invalid) {
                return new FallbackEmailDeliveryService(env, "Set APP_PUBLIC_BASE_URL to the public HTTPS app URL");
            }
        }
        return new SmtpEmailDeliveryService(host,
                Integer.parseInt(value(env, "app.email.smtp.port", "SMTP_PORT", "587")),
                value(env, "app.email.smtp.username", "SMTP_USERNAME", ""),
                value(env, "app.email.smtp.password", "SMTP_PASSWORD", ""),
                value(env, "app.email.from", "APP_EMAIL_FROM", "no-reply@vakeeldesk.local"),
                baseUrl,
                Boolean.parseBoolean(value(env, "app.email.smtp.starttls", "SMTP_STARTTLS", "true")),
                Boolean.parseBoolean(value(env, "app.email.smtp.ssl", "SMTP_SSL", "false")),
                env.getProperty("app.email.smtp.timeout-ms", Integer.class, 8000));
    }

    private String value(Environment env, String property, String variable, String fallback) {
        return env.getProperty(property, env.getProperty(variable, fallback));
    }
}
