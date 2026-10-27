package com.schoolmate.schoolassistant.agent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.schoolmate.schoolassistant.agent.dto.ChatResponse;
import com.schoolmate.systemservices.resilience.ResilienceService;
import com.schoolmate.systemservices.shared.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs the agentic loop against Groq's OpenAI-compatible chat-completions API: send the
 * conversation + tool definitions, execute whatever tools the model calls via
 * {@link AssistantToolDispatcher}, feed the results back, and repeat until the model
 * gives a final text answer. Protected by circuit breaker and graceful degradation.
 */
@Service
public class AssistantService {

    private static final String SYSTEM_PROMPT = """
            You are SchoolmateAI, the in-app assistant on Schoolmate, helping a staff member and students at \
            their school manage students, attendance, grades and fees. You act only within that \
            school's own data — you have no visibility into any other school. Use the tools \
            available to look up real data before answering, and to carry out changes the user \
            asks for. Look up IDs (class, arm, term, subject, student) via the list_* tools before \
            using them in another tool — never guess an ID. If a request is ambiguous (e.g. which \
            student, which term) or is a destructive action like deleting a student, ask a brief \
            clarifying question instead of guessing. After taking action, summarize what you did \
            in plain language.""";

    private static final int MAX_TOOL_ITERATIONS = 6;

    private final RestClient restClient;
    private final AssistantToolDispatcher dispatcher;
    private final ResilienceService resilienceService;
    private final ObjectMapper objectMapper;
    private final String model;
    private final boolean configured;
    private final List<Map<String, Object>> tools;

    public AssistantService(AssistantToolDispatcher dispatcher,
                            ResilienceService resilienceService,
                            ObjectMapper objectMapper,
                            @Value("${app.groq.base-url}") String baseUrl,
                            @Value("${app.groq.api-key}") String apiKey,
                            @Value("${app.groq.model}") String model) {
        this.dispatcher = dispatcher;
        this.resilienceService = resilienceService;
        this.objectMapper = objectMapper;
        this.model = model;
        this.configured = apiKey != null && !apiKey.isBlank();

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(20));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
        this.tools = loadTools();
    }

    @SuppressWarnings("unchecked")
    public ChatResponse chat(String message, List<Map<String, Object>> history) {
        if (!configured) {
            throw ApiException.badRequest("The AI assistant isn't set up yet — ask an admin to configure GROQ_API_KEY.");
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        if (history != null) {
            messages.addAll(history);
        }
        messages.add(Map.of("role", "user", "content", message));

        List<String> actions = new ArrayList<>();

        for (int i = 0; i < MAX_TOOL_ITERATIONS; i++) {
            Map<String, Object> responseBody = callWithResilience(messages);
            if (responseBody == null || !responseBody.containsKey("choices")) {
                return new ChatResponse(
                        "The AI assistant is temporarily unavailable or experiencing high load. Please try again shortly or use the dashboard directly.",
                        actions,
                        stripSystemMessage(messages)
                );
            }

            Map<String, Object> choice = ((List<Map<String, Object>>) responseBody.get("choices")).get(0);
            Map<String, Object> responseMessage = (Map<String, Object>) choice.get("message");
            List<Map<String, Object>> toolCalls = (List<Map<String, Object>>) responseMessage.get("tool_calls");

            if (toolCalls == null || toolCalls.isEmpty()) {
                String reply = (String) responseMessage.getOrDefault("content", "");
                return new ChatResponse(reply, actions, stripSystemMessage(messages));
            }

            messages.add(responseMessage);

            for (Map<String, Object> toolCall : toolCalls) {
                String callId = (String) toolCall.get("id");
                Map<String, Object> function = (Map<String, Object>) toolCall.get("function");
                String toolName = (String) function.get("name");
                Map<String, Object> input = parseArguments((String) function.get("arguments"));

                ToolResult result = dispatcher.dispatch(toolName, input);
                if (result.actionLog() != null) {
                    actions.add(result.actionLog());
                }

                Map<String, Object> toolMessage = new HashMap<>();
                toolMessage.put("role", "tool");
                toolMessage.put("tool_call_id", callId);
                toolMessage.put("content", result.error() ? "Error: " + result.data() : toJson(result.data()));
                messages.add(toolMessage);
            }
        }

        return new ChatResponse("I wasn't able to finish that — could you try rephrasing or breaking it into smaller steps?",
                actions, stripSystemMessage(messages));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> callWithResilience(List<Map<String, Object>> messages) {
        return resilienceService.executeWithResilience(
                "groq-ai",
                2,
                1000,
                () -> restClient.post()
                        .uri("")
                        .body(Map.of(
                                "model", model,
                                "messages", messages,
                                "tools", tools,
                                "tool_choice", "auto"
                        ))
                        .retrieve()
                        .body(Map.class),
                () -> null
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseArguments(String argumentsJson) {
        try {
            return objectMapper.readValue(argumentsJson, Map.class);
        } catch (Exception e) {
            return Map.of();
        }
    }

    private List<Map<String, Object>> stripSystemMessage(List<Map<String, Object>> messages) {
        return messages.stream().filter(m -> !"system".equals(m.get("role"))).toList();
    }

    private String toJson(Object data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return String.valueOf(data);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> loadTools() {
        try {
            var resource = new ClassPathResource("assistant/tools.json");
            return objectMapper.readValue(resource.getInputStream(), List.class);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load assistant/tools.json", e);
        }
    }
}
