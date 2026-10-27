package com.schoolmate.studentmanagement.records.service;

import com.schoolmate.academicmanagement.setup.repository.ClassArmRepository;
import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.notificationsystem.delivery.event.StudentEnrolledEvent;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.studentmanagement.records.dto.StudentRequest;
import com.schoolmate.studentmanagement.records.entity.Student;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private ClassArmRepository classArmRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private StudentService studentService;
    private final UUID schoolId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        studentService = new StudentService(studentRepository, classArmRepository, auditService, eventPublisher);
        TenantContext.set(schoolId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void create_rejectsDuplicateAdmissionNumberInSameSchool() {
        StudentRequest request = new StudentRequest("STU001", "Chidi Eze", null, null, null, null, null, null);
        when(studentRepository.existsBySchoolIdAndAdmissionNumber(schoolId, "STU001")).thenReturn(true);

        assertThatThrownBy(() -> studentService.create(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Admission number already in use");

        verify(studentRepository, never()).save(any());
    }

    @Test
    void create_savesStudentScopedToCurrentSchool() {
        StudentRequest request = new StudentRequest("STU002", "Ngozi Ade", null, null, null, null, null, null);
        when(studentRepository.existsBySchoolIdAndAdmissionNumber(schoolId, "STU002")).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = studentService.create(request);

        assertThat(response.fullName()).isEqualTo("Ngozi Ade");
        assertThat(response.admissionNumber()).isEqualTo("STU002");

        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(studentRepository).save(captor.capture());
        assertThat(captor.getValue().getSchoolId()).isEqualTo(schoolId);
    }

    @Test
    void create_failsFast_whenNoTenantContext() {
        TenantContext.clear();
        StudentRequest request = new StudentRequest("STU004", "Ada Obi", null, null, null, null, null, null);

        assertThatThrownBy(() -> studentService.create(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("No tenant context");
    }

    @Test
    void get_rejectsCrossTenantStudentLookup() {
        UUID otherStudentId = UUID.randomUUID();
        when(studentRepository.findByIdAndSchoolId(otherStudentId, schoolId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.get(otherStudentId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Student not found");
    }

    @Test
    void create_publishesEnrollmentEvent_forNotificationToHandleAfterCommit() {
        StudentRequest request = new StudentRequest(
                "STU003", "Bola Musa", null, null, null, "Mrs Musa", "08012345678", "guardian@example.com");
        when(studentRepository.existsBySchoolIdAndAdmissionNumber(schoolId, "STU003")).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        studentService.create(request);

        ArgumentCaptor<StudentEnrolledEvent> captor = ArgumentCaptor.forClass(StudentEnrolledEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().guardianPhone()).isEqualTo("08012345678");
        assertThat(captor.getValue().guardianEmail()).isEqualTo("guardian@example.com");
        assertThat(captor.getValue().studentFullName()).isEqualTo("Bola Musa");
    }
}
