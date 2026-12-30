package com.advocate.office.domain.ai;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.http.HttpStatus;

class AiGenerationTest {
    final CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "fiction@example.test", "ADVOCATE");
    final MockEnvironment env = new MockEnvironment().withProperty("app.ai.development.provider", "groq")
            .withProperty("app.ai.development.free-account-confirmed", "true")
            .withProperty("GROQ_API_KEY", "fixture").withProperty("app.ai.development.model", "test-model")
            .withProperty("app.ai.development.daily-token-limit", "50000");
    final AiUsage usage = mock(AiUsage.class);
    final ChatProvider provider = mock(ChatProvider.class);
    final AiGeneration service = new AiGeneration(env, provider, usage);

    @Test void externalRouteRefusesPrivateSourcesBeforeTransportOrReservation() {
        assertThatThrownBy(() -> service.localDocument(user, AiGeneration.Task.SUMMARY, "private")).isInstanceOf(ApiException.class);
        verifyNoInteractions(provider, usage);
    }
    @Test void structuredCaseGenerationRequiresConfirmedLocalOnlyRoute() {
        assertThatThrownBy(() -> service.generateStructured(user, AiGeneration.Task.DRAFT, "DRAFT", "private evidence"))
                .isInstanceOf(ApiException.class);
        env.setProperty("app.ai.development.provider", "ollama");
        assertThatThrownBy(() -> service.generateStructured(user, AiGeneration.Task.SUMMARY, "SUMMARY", "private evidence"))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(provider, usage);
    }
    @Test void disabledWorkerRejectsNewJobsAndEnabledWorkerRequiresSafeRoute() {
        assertThatThrownBy(() -> AiRoute.ensureJobProcessingAvailable(env))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("ai_worker_disabled"));
        env.setProperty("app.ai.worker.enabled", "true");
        assertThatThrownBy(() -> AiRoute.ensureJobProcessingAvailable(env)).isInstanceOf(ApiException.class);
        env.setProperty("app.ai.development.provider", "ollama");
        env.setProperty("app.ai.development.local-only-confirmed", "true");
        assertThatCode(() -> AiRoute.ensureJobProcessingAvailable(env)).doesNotThrowAnyException();
        env.setActiveProfiles("gcp");
        assertThatThrownBy(() -> AiRoute.ensureJobProcessingAvailable(env)).isInstanceOf(ApiException.class);
    }
    @Test void structuredLocalGenerationSuppliesRequiredFields() throws Exception {
        env.setProperty("app.ai.development.provider", "ollama");
        env.setProperty("app.ai.development.local-only-confirmed", "true");
        when(provider.generateStructured(any(), anyString(), anyString(), anyInt()))
                .thenReturn(new ChatProvider.Completion("{}", 12, 6));
        assertThat(service.generateStructured(user, AiGeneration.Task.DRAFT, "DRAFT", "fictional evidence").provider())
                .isEqualTo("ollama");
        verify(provider).generateStructured(eq(AiRoute.configured(env)),
                argThat(instructions -> instructions.contains("caseId") && instructions.contains("sections")
                        && instructions.contains("sourceRefs")), eq("fictional evidence"), anyInt());
    }
    @Test void productionDoesNotInheritDevelopmentSettings() {
        env.setActiveProfiles("gcp");
        assertThatThrownBy(() -> service.evaluate(user, AiGeneration.Task.SUMMARY)).isInstanceOf(ApiException.class);
        verifyNoInteractions(provider, usage);
    }
    @Test void changingProductionDestinationRequiresNewSourceApproval() {
        env.setActiveProfiles("gcp");
        env.setProperty("app.ai.production.provider", "compatible");
        env.setProperty("app.ai.production.model", "model-b");
        env.setProperty("app.ai.production.chat-endpoint", "https://second.example.test/v1/chat/completions");
        env.setProperty("app.ai.production.approved-zero-cost", "true");
        env.setProperty("app.ai.production.private-processing-approved", "true");
        env.setProperty("app.ai.production.api-key", "fixture");
        env.setProperty("app.ai.production.daily-token-limit", "10000");
        var previous = new AiGeneration.Destination("compatible", "model-b", java.net.URI.create("https://first.example.test/v1/chat/completions"));
        assertThatThrownBy(() -> service.approvedDocument(user, AiGeneration.Task.SUMMARY, "private source", previous))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(provider, usage);
    }
    @Test void unconfirmedExternalAccountCannotBeUsed() {
        env.setProperty("app.ai.development.free-account-confirmed", "false");
        assertThatThrownBy(() -> service.evaluate(user, AiGeneration.Task.SUMMARY)).isInstanceOf(ApiException.class);
        verifyNoInteractions(provider, usage);
    }
    @Test void missingGroqKeyFailsBeforeSendingData() {
        env.setProperty("GROQ_API_KEY", "");
        assertThatThrownBy(() -> service.evaluate(user, AiGeneration.Task.DRAFT)).isInstanceOf(ApiException.class);
        verifyNoInteractions(provider, usage);
    }
    @Test void unicodeChunkCoverageIsExact() {
        String original = "फाइल ₹12,450\n".repeat(50) + "last 🔏 sentence";
        var chunks = AiText.chunks(original, 39);
        assertThat(String.join("", chunks)).isEqualTo(original);
        assertThat(chunks).allSatisfy(chunk -> assertThat(AiText.estimate(chunk)).isLessThanOrEqualTo(39));
    }
    @Test void boundedRetryReservesEachAttemptAndNeverChangesRoute() throws Exception {
        when(provider.generate(any(), anyString(), anyString(), anyInt())).thenThrow(
                new ProviderFailure("ai_provider_limit", HttpStatus.TOO_MANY_REQUESTS, 0));
        assertThatThrownBy(() -> service.evaluate(user, AiGeneration.Task.DRAFT)).isInstanceOf(ApiException.class);
        verify(provider, times(2)).generate(eq(AiRoute.configured(env)), anyString(), eq(AiGeneration.FIXTURE), anyInt());
        verify(usage, times(2)).reserve(eq(user), any(), eq(0), eq("DRAFT"), any(), anyInt());
    }
    @Test void permanentQuotaAndUncertainExecutionStopAfterOneAttempt() throws Exception {
        when(provider.generate(any(), anyString(), anyString(), anyInt())).thenThrow(
                new ProviderFailure("ai_provider_limit", HttpStatus.TOO_MANY_REQUESTS, -1), new java.io.IOException());
        for(int i = 0; i < 2; i++) assertThatThrownBy(() -> service.evaluate(user, AiGeneration.Task.DRAFT)).isInstanceOf(ApiException.class);
        verify(provider, times(2)).generate(any(), anyString(), anyString(), anyInt());
    }
}
