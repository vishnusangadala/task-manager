package com.eulerity.taskmanager.ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.eulerity.taskmanager.exception.LlmClientException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class OpenAiLlmClient implements LlmClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private final String apiKey;
    private final String model;
    private final String url;
    private final long timeoutSeconds;

    public OpenAiLlmClient(
            ObjectMapper objectMapper,

            @Value("${llm.api.key:}") String apiKey,
            @Value("${llm.api.model:}") String model,
            @Value("${llm.api.url:}") String url,
            @Value("${llm.api.timeout-seconds:30}") long timeoutSeconds
    ) {

        this.objectMapper = objectMapper;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();

        this.apiKey = apiKey;
        this.model = model;
        this.url = url;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public LlmResponse complete(LlmRequest request) {

        if (apiKey.isBlank()) {
            throw new LlmClientException("OpenAI API key is missing");
        }

        try {

            String requestBody = buildRequestBody(request);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            return extractResponse(response.body());

        }
        catch (IOException e) {
            throw new LlmClientException("Failed to communicate with OpenAI", e);
        }
        catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new LlmClientException("OpenAI request interrupted", e);
        }
    }

    private String buildRequestBody(LlmRequest request) {

        try {

            JsonNode body = objectMapper.createObjectNode()
                    .put("model", model)
                    .put("max_tokens", request.maxTokens())
                    .set("messages",
                            objectMapper.createArrayNode()
                                    .add(
                                            objectMapper.createObjectNode()
                                                    .put("role", "system")
                                                    .put("content", request.systemPrompt())
                                    )
                                    .add(
                                            objectMapper.createObjectNode()
                                                    .put("role", "user")
                                                    .put("content", request.userPrompt())
                                    )
                    );

            return objectMapper.writeValueAsString(body);

        }
        catch (Exception e) {
            throw new LlmClientException("Failed to build OpenAI request body", e);
        }
    }

    private LlmResponse extractResponse(String responseBody) {

        try {

            JsonNode root = objectMapper.readTree(responseBody);

            JsonNode choices = root.get("choices");

            if (choices == null || !choices.isArray() || choices.isEmpty()) {
                throw new LlmClientException("OpenAI response missing choices");
            }

            JsonNode contentNode = choices.get(0)
                    .path("message")
                    .path("content");

            if (contentNode.isMissingNode()) {
                throw new LlmClientException("OpenAI response missing content");
            }

            String content = contentNode.asText();

            if (content.isBlank()) {
                throw new LlmClientException("OpenAI response content is blank");
            }

            return new LlmResponse(content);

        }
        catch (IOException e) {
            throw new LlmClientException("Failed to parse OpenAI response", e);
        }
    }
}