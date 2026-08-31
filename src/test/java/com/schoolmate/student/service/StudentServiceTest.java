package com.schoolmate.student.service;

import com.schoolmate.academic.repository.ClassArmRepository;
import com.schoolmate.audit.service.AuditService;
import com.schoolmate.common.ApiException;
import com.schoolmate.notification.event.StudentEnrolledEvent;
import com.schoolmate.security.TenantContext;
import com.schoolmate.student.dto.StudentRequest;
import com.schoolmate.student.entity.Student;
import com.schoolmate.student.repository.StudentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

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
    void create_rejectsDuplicateAdmissionNumber() {
        StudentRequest request = new StudentRequest("STU001", "Chidi Eze", null, null, null, null, null, null);
        when(studentRepository.existsByAdmissionNumber("STU001")).thenReturn(true);

        assertThatThrownBy(() -> studentService.create(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Admission number already in use");

        verify(studentRepository, never()).save(any());
    }

    @Test
    void create_savesStudentScopedToCurrentSchool() {
        StudentRequest request = new StudentRequest("STU002", "Ngozi Ade", null, null, null, null, null, null);
        when(studentRepository.existsByAdmissionNumber("STU002")).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = studentService.create(request);

        assertThat(response.fullName()).isEqualTo("Ngozi Ade");
        assertThat(response.admissionNumber()).isEqualTo("STU002");

        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(studentRepository).save(captor.capture());
        assertThat(captor.getValue().getSchoolId()).isEqualTo(schoolId);
    }

    @Test
    void create_publishesEnrollmentEvent_forNotificationToHandleAfterCommit() {
        StudentRequest request = new StudentRequest("STU003", "Bola Musa", null, null, null, "Mrs Musa", "08012345678", null);
        when(studentRepository.existsByAdmissionNumber("STU003")).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        studentService.create(request);

        ArgumentCaptor<StudentEnrolledEvent> captor = ArgumentCaptor.forClass(StudentEnrolledEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().guardianPhone()).isEqualTo("08012345678");
        assertThat(captor.getValue().studentFullName()).isEqualTo("Bola Musa");
    }
}
