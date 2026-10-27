package com.schoolmate.schoolassistant.agent.service;

/** Outcome of executing one tool call: the data to hand back to the model, and a human-readable log line. */
public record ToolResult(Object data, String actionLog, boolean error) {

    public static ToolResult ok(Object data, String actionLog) {
        return new ToolResult(data, actionLog, false);
    }

    public static ToolResult failure(String message) {
        return new ToolResult(message, null, true);
    }
}
