package com.schoolmate.grading.service;

import com.schoolmate.academic.entity.Term;
import com.schoolmate.academic.repository.TermRepository;
import com.schoolmate.audit.service.AuditService;
import com.schoolmate.common.ApiException;
import com.schoolmate.grading.dto.*;
import com.schoolmate.grading.entity.Score;
import com.schoolmate.grading.entity.Subject;
import com.schoolmate.grading.repository.ScoreRepository;
import com.schoolmate.grading.repository.SubjectRepository;
import com.schoolmate.security.TenantContext;
import com.schoolmate.student.entity.Student;
import com.schoolmate.student.repository.StudentRepository;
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

    public List<SubjectResponse> listSubjects() {
        return subjectRepository.findAllBySchoolId(TenantContext.get()).stream().map(SubjectResponse::from).toList();
    }

    public SubjectResponse createSubject(SubjectRequest request) {
        Subject subject = new Subject();
        subject.setSchoolId(TenantContext.get());
        subject.setName(request.name());
        subject.setCode(request.code());
        return SubjectResponse.from(subjectRepository.save(subject));
    }

    public List<ScoreResponse> recordScores(RecordScoresRequest request) {
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
        Term term = termRepository.findById(request.termId())
                .orElseThrow(() -> ApiException.notFound("Term not found"));

        List<ScoreResponse> results = request.entries().stream()
                .map(entry -> recordOne(subject, term, entry))
                .map(ScoreResponse::from)
                .toList();

        auditService.log("SCORES_RECORDED", "Subject", subject.getId(),
                subject.getName() + " — " + results.size() + " student(s), " + term.getLabel());
        return results;
    }

    public ReportCardResponse reportCard(UUID studentId, UUID termId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        Term term = termRepository.findById(termId)
                .orElseThrow(() -> ApiException.notFound("Term not found"));

        List<ScoreResponse> scores = scoreRepository.findAllByStudentIdAndTermId(studentId, termId).stream()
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

    private Score recordOne(Subject subject, Term term, ScoreEntry entry) {
        Student student = studentRepository.findById(entry.studentId())
                .orElseThrow(() -> ApiException.notFound("Student not found"));

        Score score = scoreRepository.findByStudentIdAndSubjectIdAndTermId(student.getId(), subject.getId(), term.getId())
                .orElseGet(Score::new);

        score.setSchoolId(TenantContext.get());
        score.setStudent(student);
        score.setSubject(subject);
        score.setTerm(term);
        score.setCaScore(entry.caScore());
        score.setExamScore(entry.examScore());
        return scoreRepository.save(score);
    }
}
