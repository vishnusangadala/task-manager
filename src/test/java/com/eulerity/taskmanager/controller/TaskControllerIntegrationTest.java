package com.eulerity.taskmanager.controller;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eulerity.taskmanager.domain.Priority;
import com.eulerity.taskmanager.domain.Status;
import com.eulerity.taskmanager.domain.Task;
import com.eulerity.taskmanager.dto.TaskRequest;
import com.eulerity.taskmanager.repository.TaskRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class TaskControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TaskRepository taskRepository;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
    }

    @Test
    void create_returns201WithLocationHeader() throws Exception {

        TaskRequest request = new TaskRequest(
                "Submit assignment",
                "Finish the take-home assignment",
                LocalDate.of(2026, 5, 25),
                Priority.HIGH,
                null
        );

        mvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.title")
                        .value("Submit assignment"))
                .andExpect(jsonPath("$.status")
                        .value("TODO"));
    }

    @Test
    void findAll_returnsCreatedTasks() throws Exception {

        taskRepository.save(new Task(
                "Write docs",
                "Document APIs",
                LocalDate.of(2026, 5, 30),
                Priority.MEDIUM,
                Status.TODO
        ));

        mvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(1));
    }

    @Test
    void findById_returnsTask() throws Exception {

        Task task = taskRepository.save(new Task(
                "Review code",
                "Review PR changes",
                LocalDate.of(2026, 5, 28),
                Priority.HIGH,
                Status.IN_PROGRESS
        ));

        mvc.perform(get("/tasks/{id}", task.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(task.getId()));
    }

    @Test
    void findById_returns404WhenMissing() throws Exception {

        mvc.perform(get("/tasks/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404));
    }

    @Test
    void update_returnsUpdatedTask() throws Exception {

        Task task = taskRepository.save(new Task(
                "Old title",
                "Old description",
                LocalDate.of(2026, 5, 26),
                Priority.LOW,
                Status.TODO
        ));

        TaskRequest request = new TaskRequest(
                "Updated title",
                "Updated description",
                LocalDate.of(2026, 6, 1),
                Priority.HIGH,
                Status.DONE
        );

        mvc.perform(put("/tasks/{id}", task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Updated title"))
                .andExpect(jsonPath("$.status")
                        .value("DONE"));
    }

    @Test
    void update_returns400WhenStatusNull() throws Exception {

        Task task = taskRepository.save(new Task(
                "Task",
                "Description",
                LocalDate.of(2026, 5, 26),
                Priority.MEDIUM,
                Status.TODO
        ));

        TaskRequest request = new TaskRequest(
                "Updated task",
                "Updated description",
                LocalDate.of(2026, 6, 5),
                Priority.HIGH,
                null
        );

        mvc.perform(put("/tasks/{id}", task.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void delete_returns204AndRemoves() throws Exception {

        Long taskId = seed();

        mvc.perform(delete("/tasks/{id}", taskId))
                .andExpect(status().isNoContent());

        mvc.perform(get("/tasks/{id}", taskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_returns400OnValidationFailure() throws Exception {

        String invalidRequest = """
                {
                  "title": "",
                  "description": "Invalid request",
                  "priority": "HIGH"
                }
                """;

        mvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors")
                        .isArray())
                .andExpect(jsonPath("$.fieldErrors[0].field")
                        .value("title"));
    }

    private Long seed() throws Exception {

        TaskRequest request = new TaskRequest(
                "Seed task",
                "Seed description",
                LocalDate.of(2026, 5, 27),
                Priority.MEDIUM,
                Status.TODO
        );

        String response = mvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);

        Long id = json.get("id").asLong();

        assertThat(id).isNotNull();

        return id;
    }
}