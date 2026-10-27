package com.schoolmate.attendancesystem.student.service;

import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.attendancesystem.student.dto.AttendanceEntry;
import com.schoolmate.attendancesystem.student.dto.MarkAttendanceRequest;
import com.schoolmate.attendancesystem.student.entity.AttendanceRecord;
import com.schoolmate.attendancesystem.student.enums.AttendanceStatus;
import com.schoolmate.attendancesystem.student.repository.AttendanceRepository;
import com.schoolmate.notificationsystem.delivery.event.StudentAbsentEvent;
import com.schoolmate.studentmanagement.records.entity.Student;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.systemservices.shared.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private AttendanceService attendanceService;
    private final UUID schoolId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        attendanceService = new AttendanceService(attendanceRepository, studentRepository, auditService, eventPublisher);
        TenantContext.set(schoolId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void markForClass_rejectsStudentFromDifferentSchool() {
        UUID otherStudentId = UUID.randomUUID();
        when(studentRepository.findByIdAndSchoolId(otherStudentId, schoolId)).thenReturn(Optional.empty());

        MarkAttendanceRequest request = new MarkAttendanceRequest(
                LocalDate.now(),
                List.of(new AttendanceEntry(otherStudentId, AttendanceStatus.PRESENT, "On time"))
        );

        assertThatThrownBy(() -> attendanceService.markForClass(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Student not found");
    }

    @Test
    void markForClass_savesRecordScopedToTenant() {
        UUID studentId = UUID.randomUUID();
        Student student = new Student();
        student.setId(studentId);
        student.setSchoolId(schoolId);
        student.setFullName("Tunde Bakare");

        LocalDate today = LocalDate.now();
        when(studentRepository.findByIdAndSchoolId(studentId, schoolId)).thenReturn(Optional.of(student));
        when(attendanceRepository.findBySchoolIdAndStudentIdAndDate(schoolId, studentId, today)).thenReturn(Optional.empty());
        when(attendanceRepository.save(any(AttendanceRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        MarkAttendanceRequest request = new MarkAttendanceRequest(
                today,
                List.of(new AttendanceEntry(studentId, AttendanceStatus.PRESENT, null))
        );

        var response = attendanceService.markForClass(request);
        assertThat(response).hasSize(1);

        ArgumentCaptor<AttendanceRecord> captor = ArgumentCaptor.forClass(AttendanceRecord.class);
        verify(attendanceRepository).save(captor.capture());
        assertThat(captor.getValue().getSchoolId()).isEqualTo(schoolId);
        assertThat(captor.getValue().getStatus()).isEqualTo(AttendanceStatus.PRESENT);
    }
}
