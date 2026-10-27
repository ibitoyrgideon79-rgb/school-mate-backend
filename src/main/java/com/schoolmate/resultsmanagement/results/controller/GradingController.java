package com.schoolmate.resultsmanagement.results.controller;

import com.schoolmate.systemservices.shared.ApiResponse;
import com.schoolmate.resultsmanagement.results.dto.*;
import com.schoolmate.resultsmanagement.results.service.GradingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/grading")
public class GradingController {

    private final GradingService gradingService;

    public GradingController(GradingService gradingService) {
        this.gradingService = gradingService;
    }

    @GetMapping("/subjects")
    public ApiResponse<List<SubjectResponse>> listSubjects() {
        return ApiResponse.ok(gradingService.listSubjects());
    }

    @PostMapping("/subjects")
    public ApiResponse<SubjectResponse> createSubject(@Valid @RequestBody SubjectRequest request) {
        return ApiResponse.ok(gradingService.createSubject(request));
    }

    @PostMapping("/scores")
    public ApiResponse<List<ScoreResponse>> recordScores(@Valid @RequestBody RecordScoresRequest request) {
        return ApiResponse.ok(gradingService.recordScores(request));
    }

    @GetMapping("/report-card/{studentId}")
    public ApiResponse<ReportCardResponse> reportCard(@PathVariable UUID studentId, @RequestParam UUID termId) {
        return ApiResponse.ok(gradingService.reportCard(studentId, termId));
    }
}
