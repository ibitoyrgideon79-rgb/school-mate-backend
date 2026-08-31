package com.schoolmate.student.service;

import com.schoolmate.academic.entity.ClassArm;
import com.schoolmate.academic.repository.ClassArmRepository;
import com.schoolmate.audit.service.AuditService;
import com.schoolmate.common.ApiException;
import com.schoolmate.common.PagedResponse;
import com.schoolmate.notification.event.StudentEnrolledEvent;
import com.schoolmate.security.TenantContext;
import com.schoolmate.student.dto.StudentRequest;
import com.schoolmate.student.dto.StudentResponse;
import com.schoolmate.student.entity.Student;
import com.schoolmate.student.repository.StudentRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * {@code @Transactional} at class level: list()/get() map entities whose lazy classArm
 * association was loaded from the DB without a fetch join — see AcademicService for why that
 * needs to happen inside the loading transaction, not after. (search() already fetch-joins, so
 * it doesn't strictly need this, but there's no harm in it running inside a transaction too.)
 */
@Service
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;
    private final ClassArmRepository classArmRepository;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public StudentService(StudentRepository studentRepository, ClassArmRepository classArmRepository,
                           AuditService auditService, ApplicationEventPublisher eventPublisher) {
        this.studentRepository = studentRepository;
        this.classArmRepository = classArmRepository;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    public List<StudentResponse> list(UUID classArmId) {
        List<Student> students = classArmId != null
                ? studentRepository.findAllByClassArmId(classArmId)
                : studentRepository.findAllBySchoolId(TenantContext.get());
        return students.stream().map(StudentResponse::from).toList();
    }

    public PagedResponse<StudentResponse> search(int page, int size) {
        var result = studentRepository.searchBySchoolId(
                TenantContext.get(),
                PageRequest.of(page, size, Sort.by("fullName"))
        ).map(StudentResponse::from);
        return PagedResponse.from(result);
    }

    public StudentResponse get(UUID id) {
        return StudentResponse.from(findOwned(id));
    }

    public StudentResponse create(StudentRequest request) {
        if (studentRepository.existsByAdmissionNumber(request.admissionNumber())) {
            throw ApiException.conflict("Admission number already in use");
        }

        Student student = new Student();
        student.setSchoolId(TenantContext.get());
        applyRequest(student, request);
        student = studentRepository.save(student);

        eventPublisher.publishEvent(new StudentEnrolledEvent(
                student.getGuardianPhone(), student.getGuardianName(), student.getFullName()));

        auditService.log("STUDENT_CREATED", "Student", student.getId(), student.getFullName());
        return StudentResponse.from(student);
    }

    public StudentResponse update(UUID id, StudentRequest request) {
        Student student = findOwned(id);
        applyRequest(student, request);
        student = studentRepository.save(student);
        auditService.log("STUDENT_UPDATED", "Student", student.getId(), student.getFullName());
        return StudentResponse.from(student);
    }

    public void delete(UUID id) {
        Student student = findOwned(id);
        studentRepository.delete(student);
        auditService.log("STUDENT_DELETED", "Student", student.getId(), student.getFullName());
    }

    private void applyRequest(Student student, StudentRequest request) {
        student.setAdmissionNumber(request.admissionNumber());
        student.setFullName(request.fullName());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender());
        student.setGuardianName(request.guardianName());
        student.setGuardianPhone(request.guardianPhone());
        student.setGuardianEmail(request.guardianEmail());

        if (request.classArmId() != null) {
            ClassArm arm = classArmRepository.findById(request.classArmId())
                    .orElseThrow(() -> ApiException.notFound("Class arm not found"));
            student.setClassArm(arm);
        }
    }

    private Student findOwned(UUID id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        if (!student.getSchoolId().equals(TenantContext.get())) {
            throw ApiException.notFound("Student not found");
        }
        return student;
    }
}
