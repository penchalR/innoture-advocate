package com.advocate.office.domain.ai;

import java.io.IOException;

interface ChatProvider {
    record Completion(String text, Integer inputTokens, Integer outputTokens) {}
    Completion generate(AiRoute route, String instructions, String source, int outputLimit)
            throws IOException, InterruptedException, ProviderFailure;

    default Completion generateStructured(AiRoute route, String instructions, String source, int outputLimit)
            throws IOException, InterruptedException, ProviderFailure {
        return generate(route, instructions, source, outputLimit);
    }
}
