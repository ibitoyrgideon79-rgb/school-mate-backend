package com.schoolmate.resultsmanagement.results.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record RecordScoresRequest(@NotNull UUID subjectId, @NotNull UUID termId, @NotEmpty List<ScoreEntry> entries) {
}
