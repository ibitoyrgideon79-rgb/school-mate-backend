package com.schoolmate.assistant.controller;

import com.schoolmate.assistant.dto.ChatRequest;
import com.schoolmate.assistant.dto.ChatResponse;
import com.schoolmate.assistant.service.AssistantService;
import com.schoolmate.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/chat")
    public ApiResponse<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        return ApiResponse.ok(assistantService.chat(request.message(), request.history()));
    }
}
