package com.eulerity.taskmanager.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eulerity.taskmanager.ai.LlmClient;
import com.eulerity.taskmanager.ai.LlmRequest;
import com.eulerity.taskmanager.ai.LlmResponse;
import com.eulerity.taskmanager.domain.Priority;
import com.eulerity.taskmanager.domain.Status;
import com.eulerity.taskmanager.domain.Task;
import com.eulerity.taskmanager.dto.BreakdownResponse;
import com.eulerity.taskmanager.dto.SuggestRequest;
import com.eulerity.taskmanager.dto.SuggestResponse;
import com.eulerity.taskmanager.exception.LlmClientException;
import com.eulerity.taskmanager.exception.TaskNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class AiTaskSuggestionServiceTest {

    @Mock
    private LlmClient llmClient;

    @Mock
    private TaskService taskService;

    private ObjectMapper objectMapper;

    private Clock clock;

    private AiTaskSuggestionService aiTaskSuggestionService;

    @BeforeEach
    void setUp() {

        objectMapper = new ObjectMapper().findAndRegisterModules();

        clock = Clock.fixed(
                Instant.parse("2026-05-20T00:00:00Z"),
                ZoneOffset.UTC
        );

        aiTaskSuggestionService = new AiTaskSuggestionService(
                llmClient,
                objectMapper,
                clock,
                taskService
        );
    }

    @Test
    void suggest_parsesValidJsonResponse() {

        String json = """
                {
                  "title": "Submit Q4 report",
                  "description": "Finalize and submit the quarterly report",
                  "dueDate": "2026-05-23",
                  "priority": "HIGH",
                  "status": "TODO"
                }
                """;

        when(llmClient.complete(any(LlmRequest.class)))
                .thenReturn(new LlmResponse(json));

        SuggestResponse response = aiTaskSuggestionService.suggest(
                new SuggestRequest("submit q4 report by Friday")
        );

        assertThat(response.title())
                .isEqualTo("Submit Q4 report");

        assertThat(response.priority())
                .isEqualTo(Priority.HIGH);

        assertThat(response.dueDate())
                .isEqualTo(LocalDate.of(2026, 5, 22));

        assertThat(response.status())
                .isEqualTo(Status.TODO);
    }

    @Test
    void suggest_tolerantOfPreambleAroundJson() {

        String responseText = """
                Sure! Here's the task:

                {
                  "title": "Book dentist appointment",
                  "description": "Schedule annual dental checkup",
                  "dueDate": "2026-05-25",
                  "priority": "MEDIUM",
                  "status": "TODO"
                }

                Let me know if you'd like changes.
                """;

        when(llmClient.complete(any(LlmRequest.class)))
                .thenReturn(new LlmResponse(responseText));

        SuggestResponse response = aiTaskSuggestionService.suggest(
                new SuggestRequest("book dentist appointment next week")
        );

        assertThat(response.title())
                .isEqualTo("Book dentist appointment");
    }

    @Test
    void suggest_throwsWhenNoJsonInResponse() {

        when(llmClient.complete(any(LlmRequest.class)))
                .thenReturn(new LlmResponse(
                        "I cannot help with that."
                ));

        assertThatThrownBy(() ->
                aiTaskSuggestionService.suggest(
                        new SuggestRequest("invalid request")
                )
        )
                .isInstanceOf(LlmClientException.class)
                .hasMessageContaining("No JSON object found");
    }

    @Test
    void suggest_throwsWhenJsonIsMalformed() {

        String invalidJson = """
                {
                  "title": "Urgent task",
                  "description": "Something important",
                  "dueDate": "2026-05-21",
                  "priority": "URGENT",
                  "status": "TODO"
                }
                """;

        when(llmClient.complete(any(LlmRequest.class)))
                .thenReturn(new LlmResponse(invalidJson));

        assertThatThrownBy(() ->
                aiTaskSuggestionService.suggest(
                        new SuggestRequest("do something urgent")
                )
        )
                .isInstanceOf(LlmClientException.class)
                .hasMessageContaining("Failed to parse");
    }

    @Test
    void breakdown_parsesValidBreakdownResponse() {

        Task task = new Task(
                "Submit assignment",
                "Finish and submit take-home assignment",
                LocalDate.of(2026, 5, 22),
                Priority.HIGH,
                Status.TODO
        );

        when(taskService.findById(7L))
                .thenReturn(task);

        when(llmClient.complete(any(LlmRequest.class)))
                .thenReturn(new LlmResponse("""
                        {
                          "subtasks": [
                            "Draft implementation",
                            "Review code",
                            "Submit assignment"
                          ]
                        }
                        """));

        BreakdownResponse response =
                aiTaskSuggestionService.breakdown(7L);

        assertThat(response.subtasks())
                .containsExactly(
                        "Draft implementation",
                        "Review code",
                        "Submit assignment"
                );
    }

    @Test
    void breakdown_propagatesTaskNotFoundException() {

        when(taskService.findById(99L))
                .thenThrow(new TaskNotFoundException(99L));

        assertThatThrownBy(() ->
                aiTaskSuggestionService.breakdown(99L)
        )
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("99");

        verify(llmClient, never())
                .complete(any(LlmRequest.class));
    }
}
