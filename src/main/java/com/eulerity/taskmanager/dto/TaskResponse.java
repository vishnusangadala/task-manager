package com.eulerity.taskmanager.dto;

import java.time.LocalDate;

import com.eulerity.taskmanager.domain.Priority;
import com.eulerity.taskmanager.domain.Status;
import com.eulerity.taskmanager.domain.Task;

public record TaskResponse(
        Long id,
        String title,
        String description,
        LocalDate dueDate,
        Priority priority,
        Status status
) {

    public static TaskResponse from(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getDueDate(),
                task.getPriority(),
                task.getStatus()
        );
    }
}