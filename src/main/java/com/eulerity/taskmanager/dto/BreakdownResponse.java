package com.eulerity.taskmanager.dto;

import java.util.List;

public record BreakdownResponse(
        List<String> subtasks
) {
}