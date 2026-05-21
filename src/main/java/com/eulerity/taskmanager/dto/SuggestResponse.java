package com.eulerity.taskmanager.dto;

import java.time.LocalDate;

import com.eulerity.taskmanager.domain.Priority;
import com.eulerity.taskmanager.domain.Status;

public record SuggestResponse(
        String title,
        String description,
        LocalDate dueDate,
        Priority priority,
        Status status
) {
}