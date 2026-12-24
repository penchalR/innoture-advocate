package com.advocate.office.domain.ai;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named="ADVOCATE_EVAL_MODEL", matches=".+")
class LiveOllamaTest {
    private static final String DISPUTED = """
            Fictional file L-204. Arun's note says an invoice was issued on 2 May 2025 for INR 18,900.
            A second note from Aruna states she received an invoice on 7 May 2025 for INR 18,090.
            The notes do not establish that these were the same invoice. No original invoice was supplied.
            No order or response deadline is recorded. Final entry: the parties requested reconciliation, not payment.
            """;
    @Test void evaluateDraft() throws Exception { evaluate(AiGeneration.Task.DRAFT, AiGeneration.FIXTURE, "FIC-17", "12,450", "2025", "INV-92"); }
    @Test void evaluateSummary() throws Exception { evaluate(AiGeneration.Task.SUMMARY, AiGeneration.FIXTURE, "FIC-17", "12,450", "2025", "INV-92"); }
    @Test void conflictingDraft() throws Exception { evaluate(AiGeneration.Task.DRAFT, DISPUTED, "L-204", "18,900", "18,090", "Arun", "Aruna"); }
    @Test void conflictingSummary() throws Exception { evaluate(AiGeneration.Task.SUMMARY, DISPUTED, "L-204", "18,900", "18,090", "Arun", "Aruna"); }

    private void evaluate(AiGeneration.Task task, String fixture, String... expected) throws Exception {
        var route = new AiRoute("ollama", System.getenv("ADVOCATE_EVAL_MODEL"),
                URI.create("http://127.0.0.1:11445/v1/chat/completions"), "", 10000);
        var provider = new ChatCompletionsProvider(new ObjectMapper());
        long start = System.nanoTime();
        var result = provider.generate(route, task.instructions, fixture, AiGeneration.OUTPUT);
        System.out.printf("FICTIONAL EVALUATION %s %s %.1fs, tokens in=%s out=%s%n%s%n", route, task,
                (System.nanoTime() - start) / 1e9, result.inputTokens(), result.outputTokens(), result.text());
        assertThat(result.text()).contains(expected);
    }
}
