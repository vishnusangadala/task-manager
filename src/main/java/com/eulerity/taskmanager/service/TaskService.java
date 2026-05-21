package com.eulerity.taskmanager.service;

import com.eulerity.taskmanager.domain.Status;
import com.eulerity.taskmanager.domain.Task;
import com.eulerity.taskmanager.dto.TaskRequest;
import com.eulerity.taskmanager.exception.TaskNotFoundException;
import com.eulerity.taskmanager.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public Task create(TaskRequest request) {

        Status status = request.status() != null
                ? request.status()
                : Status.TODO;

        Task task = new Task(
                request.title(),
                request.description(),
                request.dueDate(),
                request.priority(),
                status
        );

        return taskRepository.save(task);
    }

    public List<Task> findAll() {
        return taskRepository.findAll();
    }

    public Task findById(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));
    }

    public Task update(Long taskId, TaskRequest request) {

        if (request.status() == null) {
            throw new IllegalArgumentException("Status is required for task update");
        }

        Task existingTask = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));

        existingTask.setTitle(request.title());
        existingTask.setDescription(request.description());
        existingTask.setDueDate(request.dueDate());
        existingTask.setPriority(request.priority());
        existingTask.setStatus(request.status());

        return taskRepository.save(existingTask);
    }

    public void delete(Long taskId) {

        if (!taskRepository.existsById(taskId)) {
            throw new TaskNotFoundException(taskId);
        }

        taskRepository.deleteById(taskId);
    }
}