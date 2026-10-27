package com.schoolmate.schoolassistant.agent.dto;

import java.util.List;
import java.util.Map;

public record ChatResponse(String reply, List<String> actions, List<Map<String, Object>> history) {
}
