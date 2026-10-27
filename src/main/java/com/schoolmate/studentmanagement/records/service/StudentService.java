package com.schoolmate.studentmanagement.records.service;

import com.schoolmate.academicmanagement.setup.entity.ClassArm;
import com.schoolmate.academicmanagement.setup.repository.ClassArmRepository;
import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.systemservices.shared.PagedResponse;
import com.schoolmate.notificationsystem.delivery.event.StudentEnrolledEvent;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.studentmanagement.records.dto.StudentRequest;
import com.schoolmate.studentmanagement.records.dto.StudentResponse;
import com.schoolmate.studentmanagement.records.entity.Student;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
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
        UUID schoolId = TenantContext.require();
        List<Student> students = classArmId != null
                ? studentRepository.findAllBySchoolIdAndClassArmId(schoolId, classArmId)
                : studentRepository.findAllBySchoolId(schoolId);
        return students.stream().map(StudentResponse::from).toList();
    }

    public PagedResponse<StudentResponse> search(int page, int size) {
        UUID schoolId = TenantContext.require();
        var result = studentRepository.searchBySchoolId(
                schoolId,
                PageRequest.of(page, size, Sort.by("fullName"))
        ).map(StudentResponse::from);
        return PagedResponse.from(result);
    }

    public StudentResponse get(UUID id) {
        return StudentResponse.from(findOwned(id));
    }

    public StudentResponse create(StudentRequest request) {
        UUID schoolId = TenantContext.require();
        if (studentRepository.existsBySchoolIdAndAdmissionNumber(schoolId, request.admissionNumber())) {
            throw ApiException.conflict("Admission number already in use");
        }

        Student student = new Student();
        student.setSchoolId(schoolId);
        applyRequest(student, request, schoolId);
        student = studentRepository.save(student);

        eventPublisher.publishEvent(new StudentEnrolledEvent(
                student.getGuardianPhone(), student.getGuardianEmail(), student.getGuardianName(), student.getFullName()));

        auditService.log("STUDENT_CREATED", "Student", student.getId(), student.getFullName());
        return StudentResponse.from(student);
    }

    public StudentResponse update(UUID id, StudentRequest request) {
        Student student = findOwned(id);
        applyRequest(student, request, student.getSchoolId());
        student = studentRepository.save(student);
        auditService.log("STUDENT_UPDATED", "Student", student.getId(), student.getFullName());
        return StudentResponse.from(student);
    }

    public void delete(UUID id) {
        Student student = findOwned(id);
        studentRepository.delete(student);
        auditService.log("STUDENT_DELETED", "Student", student.getId(), student.getFullName());
    }

    private void applyRequest(Student student, StudentRequest request, UUID schoolId) {
        student.setAdmissionNumber(request.admissionNumber());
        student.setFullName(request.fullName());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender());
        student.setGuardianName(request.guardianName());
        student.setGuardianPhone(blankToNull(request.guardianPhone()));
        student.setGuardianEmail(blankToNull(request.guardianEmail()));

        if (request.classArmId() != null) {
            ClassArm arm = classArmRepository.findByIdAndSchoolId(request.classArmId(), schoolId)
                    .orElseThrow(() -> ApiException.notFound("Class arm not found"));
            student.setClassArm(arm);
        }
    }

    private Student findOwned(UUID id) {
        UUID schoolId = TenantContext.require();
        return studentRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
