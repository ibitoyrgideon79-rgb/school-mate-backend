package com.schoolmate.attendancesystem.student.service;

import com.schoolmate.attendancesystem.student.dto.AttendanceEntry;
import com.schoolmate.attendancesystem.student.dto.AttendanceResponse;
import com.schoolmate.attendancesystem.student.dto.MarkAttendanceRequest;
import com.schoolmate.attendancesystem.student.entity.AttendanceRecord;
import com.schoolmate.attendancesystem.student.enums.AttendanceStatus;
import com.schoolmate.attendancesystem.student.repository.AttendanceRepository;
import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.systemservices.shared.PagedResponse;
import com.schoolmate.notificationsystem.delivery.event.StudentAbsentEvent;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.studentmanagement.records.entity.Student;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * {@code @Transactional} at class level: listForClass/listForStudent map entities whose
 * lazy {@code student} association was loaded from the DB (not freshly set in-memory), so it
 * must be read inside the same transaction that loaded it — see AcademicService for why.
 */
@Service
@Transactional
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public AttendanceService(AttendanceRepository attendanceRepository, StudentRepository studentRepository,
                              AuditService auditService, ApplicationEventPublisher eventPublisher) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    public List<AttendanceResponse> markForClass(MarkAttendanceRequest request) {
        UUID schoolId = TenantContext.require();
        List<AttendanceResponse> results = request.entries().stream()
                .map(entry -> markOne(schoolId, request.date(), entry))
                .map(AttendanceResponse::from)
                .toList();

        auditService.log("ATTENDANCE_MARKED", "AttendanceRecord", null,
                results.size() + " student(s) on " + request.date());
        return results;
    }

    public List<AttendanceResponse> listForClass(UUID classArmId, LocalDate date) {
        UUID schoolId = TenantContext.require();
        return attendanceRepository.findAllBySchoolIdAndStudentClassArmIdAndDate(schoolId, classArmId, date).stream()
                .map(AttendanceResponse::from)
                .toList();
    }

    public PagedResponse<AttendanceResponse> listForStudent(UUID studentId, int page, int size) {
        UUID schoolId = TenantContext.require();
        studentRepository.findByIdAndSchoolId(studentId, schoolId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));

        var result = attendanceRepository.findAllBySchoolIdAndStudentIdOrderByDateDesc(
                schoolId, studentId, PageRequest.of(page, size, Sort.unsorted())
        ).map(AttendanceResponse::from);
        return PagedResponse.from(result);
    }

    private AttendanceRecord markOne(UUID schoolId, LocalDate date, AttendanceEntry entry) {
        Student student = studentRepository.findByIdAndSchoolId(entry.studentId(), schoolId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));

        AttendanceRecord record = attendanceRepository.findBySchoolIdAndStudentIdAndDate(schoolId, student.getId(), date)
                .orElseGet(AttendanceRecord::new);

        record.setSchoolId(schoolId);
        record.setStudent(student);
        record.setDate(date);
        record.setStatus(entry.status());
        record.setRemarks(entry.remarks());
        record = attendanceRepository.save(record);

        if (entry.status() == AttendanceStatus.ABSENT) {
            eventPublisher.publishEvent(new StudentAbsentEvent(
                    student.getGuardianPhone(), student.getGuardianEmail(), student.getFullName(), date));
        }

        return record;
    }
}
