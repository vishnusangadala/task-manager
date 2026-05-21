package com.eulerity.taskmanager.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.eulerity.taskmanager.ai.JsonObjectExtractor;
import com.eulerity.taskmanager.ai.LlmClient;
import com.eulerity.taskmanager.ai.LlmRequest;
import com.eulerity.taskmanager.domain.Task;
import com.eulerity.taskmanager.dto.BreakdownResponse;
import com.eulerity.taskmanager.dto.SuggestRequest;
import com.eulerity.taskmanager.dto.SuggestResponse;
import com.eulerity.taskmanager.exception.LlmClientException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AiTaskSuggestionService {

    private static final String SUGGEST_SYSTEM_PROMPT = """
            You are a task extraction assistant.

            Today's date is: %s
            Today's weekday is: %s

            Return ONLY a valid JSON object.

            Schema:
            {
              "title": "string",
              "description": "string",
              "dueDate": "yyyy-MM-dd or null",
              "priority": "LOW | MEDIUM | HIGH",
              "status": "TODO"
            }

            Rules:
            - Status must always be TODO
            - Resolve relative dates using today's date provided above
            - Weekday references like "Friday" or "this Friday" mean the next matching calendar date
            - Return dates strictly in yyyy-MM-dd format
            - Do not return markdown
            - Do not explain anything
            - Do not include extra fields
            - Return only valid JSON
            """;

    private static final String BREAKDOWN_SYSTEM_PROMPT = """
            You are a task planning assistant.

            Return ONLY valid JSON.

            Schema:
            {
              "subtasks": [
                "string"
              ]
            }

            Rules:
            - Return 3 to 7 actionable subtasks
            - Do not include markdown
            - Do not explain anything
            - Return only valid JSON
            """;

    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final TaskService taskService;

    public AiTaskSuggestionService(
            LlmClient llmClient,
            ObjectMapper objectMapper,
            Clock clock,
            TaskService taskService
    ) {
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.taskService = taskService;
    }

    public SuggestResponse suggest(SuggestRequest request) {

        LocalDate today = LocalDate.now(clock);

        String systemPrompt = SUGGEST_SYSTEM_PROMPT.formatted(
                today,
                today.getDayOfWeek()
        );

        LlmRequest llmRequest = new LlmRequest(
                systemPrompt,
                request.input(),
                1024
        );

        String rawResponse = llmClient
                .complete(llmRequest)
                .text();

        Optional<String> extractedJson =
                JsonObjectExtractor.extractFirstObject(rawResponse);

        String json = extractedJson.orElseThrow(() ->
                new LlmClientException(
                        "No JSON object found in LLM response"
                )
        );

        try {

            SuggestResponse response = objectMapper.readValue(
                    json,
                    SuggestResponse.class
            );

            return applyRelativeDueDate(
                    request.input(),
                    response,
                    today
            );

        }
        catch (JsonProcessingException e) {

            throw new LlmClientException(
                    "Failed to parse suggest response",
                    e
            );
        }
    }

    private SuggestResponse applyRelativeDueDate(
            String input,
            SuggestResponse response,
            LocalDate today
    ) {

        Optional<LocalDate> resolvedDueDate =
                resolveRelativeDueDate(input, today);

        if (resolvedDueDate.isEmpty()) {
            return response;
        }

        return new SuggestResponse(
                response.title(),
                response.description(),
                resolvedDueDate.get(),
                response.priority(),
                response.status()
        );
    }

    private Optional<LocalDate> resolveRelativeDueDate(
            String input,
            LocalDate today
    ) {

        String normalizedInput = input.toLowerCase();

        if (containsWord(normalizedInput, "today")) {
            return Optional.of(today);
        }

        if (containsWord(normalizedInput, "tomorrow")) {
            return Optional.of(today.plusDays(1));
        }

        for (DayOfWeek dayOfWeek : DayOfWeek.values()) {

            String weekday = dayOfWeek.name().toLowerCase();

            if (containsWord(normalizedInput, weekday)) {
                return Optional.of(nextMatchingDate(today, dayOfWeek));
            }
        }

        return Optional.empty();
    }

    private LocalDate nextMatchingDate(
            LocalDate today,
            DayOfWeek dayOfWeek
    ) {

        int daysUntilMatch =
                dayOfWeek.getValue() - today.getDayOfWeek().getValue();

        if (daysUntilMatch < 0) {
            daysUntilMatch += 7;
        }

        return today.plusDays(daysUntilMatch);
    }

    private boolean containsWord(String input, String word) {

        return Pattern.compile("\\b" + word + "\\b")
                .matcher(input)
                .find();
    }

    public BreakdownResponse breakdown(Long taskId) {

        Task task = taskService.findById(taskId);

        String userPrompt = """
                Task Title: %s
                
                Description: %s
                
                Priority: %s
                
                Due Date: %s
                """.formatted(
                task.getTitle(),
                task.getDescription() != null
                        ? task.getDescription()
                        : "None",
                task.getPriority(),
                task.getDueDate() != null
                        ? task.getDueDate()
                        : "None"
        );

        LlmRequest llmRequest = new LlmRequest(
                BREAKDOWN_SYSTEM_PROMPT,
                userPrompt,
                1024
        );

        String rawResponse = llmClient
                .complete(llmRequest)
                .text();

        Optional<String> extractedJson =
                JsonObjectExtractor.extractFirstObject(rawResponse);

        String json = extractedJson.orElseThrow(() ->
                new LlmClientException(
                        "No JSON object found in LLM response"
                )
        );

        try {

            return objectMapper.readValue(
                    json,
                    BreakdownResponse.class
            );

        }
        catch (JsonProcessingException e) {

            throw new LlmClientException(
                    "Failed to parse breakdown response",
                    e
            );
        }
    }
}
