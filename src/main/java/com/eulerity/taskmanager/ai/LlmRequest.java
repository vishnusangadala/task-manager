package com.eulerity.taskmanager.ai;

public record LlmRequest(
        String systemPrompt,
        String userPrompt,
        int maxTokens
) {

    private static final int DEFAULT_MAX_TOKENS = 1024;

    public LlmRequest {

        if (systemPrompt == null) {
            systemPrompt = "";
        }

        if (userPrompt == null || userPrompt.isBlank()) {
            throw new IllegalArgumentException("User prompt must not be blank");
        }

        if (maxTokens <= 0) {
            maxTokens = DEFAULT_MAX_TOKENS;
        }
    }
}