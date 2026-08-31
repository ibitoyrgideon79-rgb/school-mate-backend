package com.schoolmate.dashboard.service;

import com.schoolmate.academic.repository.SchoolClassRepository;
import com.schoolmate.attendance.enums.AttendanceStatus;
import com.schoolmate.attendance.repository.AttendanceRepository;
import com.schoolmate.dashboard.dto.DashboardSummaryResponse;
import com.schoolmate.fee.repository.InvoiceRepository;
import com.schoolmate.security.TenantContext;
import com.schoolmate.student.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class DashboardService {

    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final AttendanceRepository attendanceRepository;
    private final InvoiceRepository invoiceRepository;

    public DashboardService(StudentRepository studentRepository, SchoolClassRepository schoolClassRepository,
                             AttendanceRepository attendanceRepository, InvoiceRepository invoiceRepository) {
        this.studentRepository = studentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.attendanceRepository = attendanceRepository;
        this.invoiceRepository = invoiceRepository;
    }

    public DashboardSummaryResponse summary() {
        var schoolId = TenantContext.get();
        return new DashboardSummaryResponse(
                studentRepository.countBySchoolId(schoolId),
                schoolClassRepository.countBySchoolId(schoolId),
                attendanceRepository.countBySchoolIdAndDateAndStatus(schoolId, LocalDate.now(), AttendanceStatus.PRESENT),
                invoiceRepository.sumOutstandingBySchoolId(schoolId)
        );
    }
}
