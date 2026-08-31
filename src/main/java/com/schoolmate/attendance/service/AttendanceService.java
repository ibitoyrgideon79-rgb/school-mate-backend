package com.schoolmate.attendance.service;

import com.schoolmate.attendance.dto.AttendanceEntry;
import com.schoolmate.attendance.dto.AttendanceResponse;
import com.schoolmate.attendance.dto.MarkAttendanceRequest;
import com.schoolmate.attendance.entity.AttendanceRecord;
import com.schoolmate.attendance.enums.AttendanceStatus;
import com.schoolmate.attendance.repository.AttendanceRepository;
import com.schoolmate.audit.service.AuditService;
import com.schoolmate.common.ApiException;
import com.schoolmate.common.PagedResponse;
import com.schoolmate.notification.event.StudentAbsentEvent;
import com.schoolmate.security.TenantContext;
import com.schoolmate.student.entity.Student;
import com.schoolmate.student.repository.StudentRepository;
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
        List<AttendanceResponse> results = request.entries().stream()
                .map(entry -> markOne(request.date(), entry))
                .map(AttendanceResponse::from)
                .toList();

        auditService.log("ATTENDANCE_MARKED", "AttendanceRecord", null,
                results.size() + " student(s) on " + request.date());
        return results;
    }

    public List<AttendanceResponse> listForClass(UUID classArmId, LocalDate date) {
        return attendanceRepository.findAllByStudentClassArmIdAndDate(classArmId, date).stream()
                .map(AttendanceResponse::from)
                .toList();
    }

    public PagedResponse<AttendanceResponse> listForStudent(UUID studentId, int page, int size) {
        var result = attendanceRepository.findAllByStudentIdOrderByDateDesc(
                studentId, PageRequest.of(page, size, Sort.unsorted())
        ).map(AttendanceResponse::from);
        return PagedResponse.from(result);
    }

    private AttendanceRecord markOne(LocalDate date, AttendanceEntry entry) {
        Student student = studentRepository.findById(entry.studentId())
                .orElseThrow(() -> ApiException.notFound("Student not found"));

        AttendanceRecord record = attendanceRepository.findByStudentIdAndDate(student.getId(), date)
                .orElseGet(AttendanceRecord::new);

        record.setSchoolId(TenantContext.get());
        record.setStudent(student);
        record.setDate(date);
        record.setStatus(entry.status());
        record.setRemarks(entry.remarks());
        record = attendanceRepository.save(record);

        if (entry.status() == AttendanceStatus.ABSENT) {
            eventPublisher.publishEvent(new StudentAbsentEvent(student.getGuardianPhone(), student.getFullName(), date));
        }

        return record;
    }
}
