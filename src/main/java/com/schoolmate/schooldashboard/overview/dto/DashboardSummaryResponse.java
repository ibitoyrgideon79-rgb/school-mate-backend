package com.schoolmate.schooldashboard.overview.dto;

import java.math.BigDecimal;

public record DashboardSummaryResponse(long totalStudents, long totalClasses, long presentToday, BigDecimal feesOutstanding) {
}
