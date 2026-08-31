package com.schoolmate.academic.service;

import com.schoolmate.academic.dto.*;
import com.schoolmate.academic.entity.AcademicSession;
import com.schoolmate.academic.entity.ClassArm;
import com.schoolmate.academic.entity.SchoolClass;
import com.schoolmate.academic.entity.Term;
import com.schoolmate.academic.repository.AcademicSessionRepository;
import com.schoolmate.academic.repository.ClassArmRepository;
import com.schoolmate.academic.repository.SchoolClassRepository;
import com.schoolmate.academic.repository.TermRepository;
import com.schoolmate.common.ApiException;
import com.schoolmate.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * {@code @Transactional} at class level: Term/ClassArm's @ManyToOne relations are lazy, and
 * {@code open-in-view} is off, so reading them (e.g. TermResponse needs term.getSession()) has to
 * happen inside the same transaction that loaded the entity — otherwise it throws
 * LazyInitializationException once the loading query's session has already closed.
 */
@Service
@Transactional
public class AcademicService {

    private final AcademicSessionRepository sessionRepository;
    private final TermRepository termRepository;
    private final SchoolClassRepository classRepository;
    private final ClassArmRepository armRepository;

    public AcademicService(AcademicSessionRepository sessionRepository, TermRepository termRepository,
                            SchoolClassRepository classRepository, ClassArmRepository armRepository) {
        this.sessionRepository = sessionRepository;
        this.termRepository = termRepository;
        this.classRepository = classRepository;
        this.armRepository = armRepository;
    }

    public List<SessionResponse> listSessions() {
        return sessionRepository.findAllBySchoolId(TenantContext.get()).stream().map(SessionResponse::from).toList();
    }

    public SessionResponse createSession(SessionRequest request) {
        AcademicSession session = new AcademicSession();
        session.setSchoolId(TenantContext.get());
        session.setLabel(request.label());
        session.setCurrent(request.current());
        return SessionResponse.from(sessionRepository.save(session));
    }

    public List<TermResponse> listTerms() {
        return termRepository.findAllBySchoolId(TenantContext.get()).stream().map(TermResponse::from).toList();
    }

    public TermResponse createTerm(TermRequest request) {
        AcademicSession session = sessionRepository.findById(request.sessionId())
                .orElseThrow(() -> ApiException.notFound("Session not found"));

        Term term = new Term();
        term.setSchoolId(TenantContext.get());
        term.setSession(session);
        term.setLabel(request.label());
        term.setCurrent(request.current());
        return TermResponse.from(termRepository.save(term));
    }

    public List<ClassResponse> listClasses() {
        return classRepository.findAllBySchoolIdOrderByLevel(TenantContext.get()).stream().map(ClassResponse::from).toList();
    }

    public ClassResponse createClass(ClassRequest request) {
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setSchoolId(TenantContext.get());
        schoolClass.setName(request.name());
        schoolClass.setLevel(request.level());
        return ClassResponse.from(classRepository.save(schoolClass));
    }

    public List<ArmResponse> listArms(UUID classId) {
        return armRepository.findAllBySchoolClassId(classId).stream().map(ArmResponse::from).toList();
    }

    public ArmResponse createArm(ArmRequest request) {
        SchoolClass schoolClass = classRepository.findById(request.classId())
                .orElseThrow(() -> ApiException.notFound("Class not found"));

        ClassArm arm = new ClassArm();
        arm.setSchoolId(TenantContext.get());
        arm.setSchoolClass(schoolClass);
        arm.setName(request.name());
        return ArmResponse.from(armRepository.save(arm));
    }
}
