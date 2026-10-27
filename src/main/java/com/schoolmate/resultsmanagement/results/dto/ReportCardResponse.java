package com.schoolmate.resultsmanagement.results.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ReportCardResponse(UUID studentId, String studentName, String className, String termLabel,
                                   List<ScoreResponse> scores, BigDecimal average) {
}
