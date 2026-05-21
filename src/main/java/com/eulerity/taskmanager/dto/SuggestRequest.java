package com.eulerity.taskmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SuggestRequest(

        @NotBlank
        @Size(max = 1000)
        String input
) {
}