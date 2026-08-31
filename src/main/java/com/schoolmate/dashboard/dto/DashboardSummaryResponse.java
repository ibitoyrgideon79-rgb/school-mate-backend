package com.schoolmate.dashboard.dto;

import java.math.BigDecimal;

public record DashboardSummaryResponse(long totalStudents, long totalClasses, long presentToday, BigDecimal feesOutstanding) {
}
