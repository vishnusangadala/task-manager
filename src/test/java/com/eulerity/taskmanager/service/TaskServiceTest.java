package com.eulerity.taskmanager.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eulerity.taskmanager.domain.Priority;
import com.eulerity.taskmanager.domain.Status;
import com.eulerity.taskmanager.domain.Task;
import com.eulerity.taskmanager.dto.TaskRequest;
import com.eulerity.taskmanager.exception.TaskNotFoundException;
import com.eulerity.taskmanager.repository.TaskRepository;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    private Task task;

    @BeforeEach
    void setUp() {

        task = new Task(
                "Write tests",
                "Add service layer tests",
                LocalDate.of(2026, 5, 25),
                Priority.HIGH,
                Status.TODO
        );
    }

    @Test
    void create_shouldDefaultStatusToTodo_whenStatusIsNull() {

        TaskRequest request = new TaskRequest(
                "Finish assignment",
                "Complete backend implementation",
                LocalDate.of(2026, 5, 30),
                Priority.MEDIUM,
                null
        );

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Task savedTask = taskService.create(request);

        ArgumentCaptor<Task> captor =
                ArgumentCaptor.forClass(Task.class);

        verify(taskRepository).save(captor.capture());

        Task capturedTask = captor.getValue();

        assertThat(savedTask.getStatus())
                .isEqualTo(Status.TODO);

        assertThat(capturedTask.getStatus())
                .isEqualTo(Status.TODO);

        assertThat(capturedTask.getTitle())
                .isEqualTo("Finish assignment");
    }

    @Test
    void findAll_shouldReturnAllTasks() {

        Task secondTask = new Task(
                "Review PR",
                "Review open pull request",
                null,
                Priority.LOW,
                Status.IN_PROGRESS
        );

        when(taskRepository.findAll())
                .thenReturn(List.of(task, secondTask));

        List<Task> tasks = taskService.findAll();

        assertThat(tasks)
                .hasSize(2)
                .extracting(Task::getTitle)
                .containsExactlyInAnyOrder(
                        "Write tests",
                        "Review PR"
                );

        verify(taskRepository).findAll();
    }

    @Test
    void findById_shouldThrowTaskNotFoundException_whenTaskDoesNotExist() {

        long missingTaskId = 999L;

        when(taskRepository.findById(missingTaskId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                taskService.findById(missingTaskId)
        )
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessage("Task not found with id: 999");

        verify(taskRepository).findById(missingTaskId);
    }

    @Test
    void findById_shouldReturnTask_whenTaskExists() {

        long taskId = 1L;

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        Task foundTask = taskService.findById(taskId);

        assertThat(foundTask)
                .isEqualTo(task);

        verify(taskRepository).findById(taskId);
    }

    @Test
    void update_shouldUpdateAndSaveTask_whenTaskExists() {

        long taskId = 1L;

        TaskRequest request = new TaskRequest(
                "Updated title",
                "Updated description",
                LocalDate.of(2026, 6, 1),
                Priority.MEDIUM,
                Status.DONE
        );

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Task updatedTask = taskService.update(taskId, request);

        assertThat(updatedTask.getTitle())
                .isEqualTo("Updated title");

        assertThat(updatedTask.getDescription())
                .isEqualTo("Updated description");

        assertThat(updatedTask.getDueDate())
                .isEqualTo(LocalDate.of(2026, 6, 1));

        assertThat(updatedTask.getPriority())
                .isEqualTo(Priority.MEDIUM);

        assertThat(updatedTask.getStatus())
                .isEqualTo(Status.DONE);

        verify(taskRepository).findById(taskId);
        verify(taskRepository).save(task);
    }

    @Test
    void update_shouldThrowIllegalArgumentException_whenStatusIsNull() {

        TaskRequest request = new TaskRequest(
                "Updated title",
                "Updated description",
                LocalDate.of(2026, 6, 1),
                Priority.HIGH,
                null
        );

        assertThatThrownBy(() ->
                taskService.update(1L, request)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Status is required for task update");

        verify(taskRepository, never()).findById(anyLong());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void delete_shouldDeleteTask_whenTaskExists() {

        long taskId = 1L;

        when(taskRepository.existsById(taskId))
                .thenReturn(true);

        taskService.delete(taskId);

        verify(taskRepository).existsById(taskId);
        verify(taskRepository).deleteById(taskId);
    }

    @Test
    void delete_shouldThrowTaskNotFoundException_whenTaskDoesNotExist() {

        long missingTaskId = 100L;

        when(taskRepository.existsById(missingTaskId))
                .thenReturn(false);

        assertThatThrownBy(() ->
                taskService.delete(missingTaskId)
        )
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessage("Task not found with id: 100");

        verify(taskRepository).existsById(missingTaskId);
        verify(taskRepository, never()).deleteById(anyLong());
    }
}
