package com.eulerity.taskmanager.controller;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eulerity.taskmanager.dto.BreakdownResponse;
import com.eulerity.taskmanager.dto.SuggestRequest;
import com.eulerity.taskmanager.dto.SuggestResponse;
import com.eulerity.taskmanager.service.AiTaskSuggestionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/tasks")
public class AiTaskController {

    private final AiTaskSuggestionService aiTaskSuggestionService;

    public AiTaskController(
            AiTaskSuggestionService aiTaskSuggestionService
    ) {
        this.aiTaskSuggestionService = aiTaskSuggestionService;
    }

    @PostMapping("/suggest")
    public SuggestResponse suggest(
            @Valid @RequestBody SuggestRequest request
    ) {
        return aiTaskSuggestionService.suggest(request);
    }

    @PostMapping("/{id}/breakdown")
    public BreakdownResponse breakdown(
            @PathVariable Long id
    ) {
        return aiTaskSuggestionService.breakdown(id);
    }
}