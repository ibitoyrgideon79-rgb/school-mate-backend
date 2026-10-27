package com.schoolmate.schooldashboard.overview.controller;

import com.schoolmate.systemservices.shared.ApiResponse;
import com.schoolmate.schooldashboard.overview.dto.DashboardSummaryResponse;
import com.schoolmate.schooldashboard.overview.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ApiResponse<DashboardSummaryResponse> summary() {
        return ApiResponse.ok(dashboardService.summary());
    }
}
