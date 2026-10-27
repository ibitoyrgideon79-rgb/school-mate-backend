package com.schoolmate.resultsmanagement.results.service;

import com.schoolmate.academicmanagement.setup.entity.Term;
import com.schoolmate.academicmanagement.setup.repository.TermRepository;
import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.resultsmanagement.results.dto.*;
import com.schoolmate.resultsmanagement.results.entity.Score;
import com.schoolmate.resultsmanagement.results.entity.Subject;
import com.schoolmate.resultsmanagement.results.repository.ScoreRepository;
import com.schoolmate.resultsmanagement.results.repository.SubjectRepository;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.studentmanagement.records.entity.Student;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/**
 * {@code @Transactional} at class level: reportCard() reads score.getSubject() and
 * student.getClassArm() on entities loaded without a fetch join — see AcademicService for why
 * that needs to happen inside the loading transaction, not after.
 */
@Service
@Transactional
public class GradingService {

    private final SubjectRepository subjectRepository;
    private final ScoreRepository scoreRepository;
    private final StudentRepository studentRepository;
    private final TermRepository termRepository;
    private final AuditService auditService;

    public GradingService(SubjectRepository subjectRepository, ScoreRepository scoreRepository,
                           StudentRepository studentRepository, TermRepository termRepository, AuditService auditService) {
        this.subjectRepository = subjectRepository;
        this.scoreRepository = scoreRepository;
        this.studentRepository = studentRepository;
        this.termRepository = termRepository;
        this.auditService = auditService;
    }

    @org.springframework.cache.annotation.Cacheable(value = com.schoolmate.systemservices.configuration.cache.CacheConfig.SUBJECTS_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require()")
    public List<SubjectResponse> listSubjects() {
        UUID schoolId = TenantContext.require();
        return subjectRepository.findAllBySchoolId(schoolId).stream().map(SubjectResponse::from).toList();
    }

    @org.springframework.cache.annotation.CacheEvict(value = com.schoolmate.systemservices.configuration.cache.CacheConfig.SUBJECTS_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require()")
    public SubjectResponse createSubject(SubjectRequest request) {
        UUID schoolId = TenantContext.require();
        Subject subject = new Subject();
        subject.setSchoolId(schoolId);
        subject.setName(request.name());
        subject.setCode(request.code());
        return SubjectResponse.from(subjectRepository.save(subject));
    }

    public List<ScoreResponse> recordScores(RecordScoresRequest request) {
        UUID schoolId = TenantContext.require();
        Subject subject = subjectRepository.findByIdAndSchoolId(request.subjectId(), schoolId)
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
        Term term = termRepository.findByIdAndSchoolId(request.termId(), schoolId)
                .orElseThrow(() -> ApiException.notFound("Term not found"));

        List<ScoreResponse> results = request.entries().stream()
                .map(entry -> recordOne(schoolId, subject, term, entry))
                .map(ScoreResponse::from)
                .toList();

        auditService.log("SCORES_RECORDED", "Subject", subject.getId(),
                subject.getName() + " — " + results.size() + " student(s), " + term.getLabel());
        return results;
    }

    public ReportCardResponse reportCard(UUID studentId, UUID termId) {
        UUID schoolId = TenantContext.require();
        Student student = studentRepository.findByIdAndSchoolId(studentId, schoolId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        Term term = termRepository.findByIdAndSchoolId(termId, schoolId)
                .orElseThrow(() -> ApiException.notFound("Term not found"));

        List<ScoreResponse> scores = scoreRepository.findAllBySchoolIdAndStudentIdAndTermId(schoolId, studentId, termId).stream()
                .map(ScoreResponse::from)
                .toList();

        BigDecimal average = scores.isEmpty()
                ? BigDecimal.ZERO
                : scores.stream().map(ScoreResponse::total).reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP);

        var arm = student.getClassArm();
        return new ReportCardResponse(
                student.getId(),
                student.getFullName(),
                arm != null ? arm.getSchoolClass().getName() + " " + arm.getName() : null,
                term.getLabel(),
                scores,
                average
        );
    }

    private Score recordOne(UUID schoolId, Subject subject, Term term, ScoreEntry entry) {
        Student student = studentRepository.findByIdAndSchoolId(entry.studentId(), schoolId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));

        Score score = scoreRepository.findBySchoolIdAndStudentIdAndSubjectIdAndTermId(schoolId, student.getId(), subject.getId(), term.getId())
                .orElseGet(Score::new);

        score.setSchoolId(schoolId);
        score.setStudent(student);
        score.setSubject(subject);
        score.setTerm(term);
        score.setCaScore(entry.caScore());
        score.setExamScore(entry.examScore());
        return scoreRepository.save(score);
    }
}
