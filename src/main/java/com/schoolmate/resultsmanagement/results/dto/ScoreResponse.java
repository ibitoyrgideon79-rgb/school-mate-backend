package com.schoolmate.resultsmanagement.results.dto;

import com.schoolmate.resultsmanagement.results.entity.Score;

import java.math.BigDecimal;
import java.util.UUID;

public record ScoreResponse(UUID subjectId, String subjectName, BigDecimal caScore, BigDecimal examScore,
                             BigDecimal total, String grade) {

    public static ScoreResponse from(Score score) {
        BigDecimal ca = score.getCaScore() != null ? score.getCaScore() : BigDecimal.ZERO;
        BigDecimal exam = score.getExamScore() != null ? score.getExamScore() : BigDecimal.ZERO;
        BigDecimal total = ca.add(exam);

        return new ScoreResponse(
                score.getSubject().getId(),
                score.getSubject().getName(),
                score.getCaScore(),
                score.getExamScore(),
                total,
                gradeFor(total)
        );
    }

    private static String gradeFor(BigDecimal total) {
        int value = total.intValue();
        if (value >= 70) return "A";
        if (value >= 60) return "B";
        if (value >= 50) return "C";
        if (value >= 45) return "D";
        if (value >= 40) return "E";
        return "F";
    }
}
