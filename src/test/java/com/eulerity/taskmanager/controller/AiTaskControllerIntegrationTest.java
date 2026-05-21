package com.eulerity.taskmanager.controller;

import com.eulerity.taskmanager.ai.LlmClient;
import com.eulerity.taskmanager.ai.LlmRequest;
import com.eulerity.taskmanager.ai.LlmResponse;
import com.eulerity.taskmanager.domain.Priority;
import com.eulerity.taskmanager.domain.Status;
import com.eulerity.taskmanager.domain.Task;
import com.eulerity.taskmanager.dto.SuggestRequest;
import com.eulerity.taskmanager.exception.LlmClientException;
import com.eulerity.taskmanager.repository.TaskRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AiTaskControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TaskRepository taskRepository;

    @MockBean
    private LlmClient llmClient;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
    }

    @Test
    void suggest_returnsParsedTask() throws Exception {

        String responseJson = """
                {
                  "title": "Submit quarterly report",
                  "description": "Finalize and submit report",
                  "dueDate": "2026-05-23",
                  "priority": "HIGH",
                  "status": "TODO"
                }
                """;

        when(llmClient.complete(any(LlmRequest.class)))
                .thenReturn(new LlmResponse(responseJson));

        SuggestRequest request = new SuggestRequest(
                "submit q4 report by Friday"
        );

        mvc.perform(post("/tasks/suggest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Submit quarterly report"))
                .andExpect(jsonPath("$.status")
                        .value("TODO"));
    }

    @Test
    void suggest_returns502WhenLlmReturnsNoJson() throws Exception {

        when(llmClient.complete(any(LlmRequest.class)))
                .thenReturn(new LlmResponse(
                        "I cannot help with that."
                ));

        SuggestRequest request = new SuggestRequest(
                "invalid request"
        );

        mvc.perform(post("/tasks/suggest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status")
                        .value(502));
    }

    @Test
    void breakdown_returnsSubtasksForExistingTask() throws Exception {

        Task task = taskRepository.save(new Task(
                "Submit assignment",
                "Finish and submit assignment",
                LocalDate.of(2026, 5, 25),
                Priority.HIGH,
                Status.TODO
        ));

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

        mvc.perform(post("/tasks/{id}/breakdown", task.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtasks[0]")
                        .value("Draft implementation"))
                .andExpect(jsonPath("$.subtasks.length()")
                        .value(3));
    }

    @Test
    void breakdown_returns404WhenTaskMissing() throws Exception {

        mvc.perform(post("/tasks/9999/breakdown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404));
    }

    @Test
    void suggest_returns400OnBlankInput() throws Exception {

        String invalidRequest = """
                {
                  "input": ""
                }
                """;

        mvc.perform(post("/tasks/suggest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors")
                        .isArray())
                .andExpect(jsonPath("$.fieldErrors[0].field")
                        .value("input"));
    }
}