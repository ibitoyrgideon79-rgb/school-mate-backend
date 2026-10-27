package com.schoolmate.schoolassistant.agent.controller;

import com.schoolmate.schoolassistant.agent.dto.ChatRequest;
import com.schoolmate.schoolassistant.agent.dto.ChatResponse;
import com.schoolmate.schoolassistant.agent.service.AssistantService;
import com.schoolmate.systemservices.shared.ApiResponse;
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
