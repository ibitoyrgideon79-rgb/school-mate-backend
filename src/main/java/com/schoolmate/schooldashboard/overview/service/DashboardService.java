package com.schoolmate.schooldashboard.overview.service;

import com.schoolmate.academicmanagement.setup.repository.SchoolClassRepository;
import com.schoolmate.attendancesystem.student.enums.AttendanceStatus;
import com.schoolmate.attendancesystem.student.repository.AttendanceRepository;
import com.schoolmate.schooldashboard.overview.dto.DashboardSummaryResponse;
import com.schoolmate.paymentsystem.schoolfees.repository.InvoiceRepository;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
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
        var schoolId = TenantContext.require();
        return new DashboardSummaryResponse(
                studentRepository.countBySchoolId(schoolId),
                schoolClassRepository.countBySchoolId(schoolId),
                attendanceRepository.countBySchoolIdAndDateAndStatus(schoolId, LocalDate.now(), AttendanceStatus.PRESENT),
                invoiceRepository.sumOutstandingBySchoolId(schoolId)
        );
    }
}
