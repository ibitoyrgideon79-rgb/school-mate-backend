package com.schoolmate.academicmanagement.setup.service;

import com.schoolmate.academicmanagement.setup.dto.*;
import com.schoolmate.academicmanagement.setup.entity.AcademicSession;
import com.schoolmate.academicmanagement.setup.entity.ClassArm;
import com.schoolmate.academicmanagement.setup.entity.SchoolClass;
import com.schoolmate.academicmanagement.setup.entity.Term;
import com.schoolmate.academicmanagement.setup.repository.AcademicSessionRepository;
import com.schoolmate.academicmanagement.setup.repository.ClassArmRepository;
import com.schoolmate.academicmanagement.setup.repository.SchoolClassRepository;
import com.schoolmate.academicmanagement.setup.repository.TermRepository;
import com.schoolmate.systemservices.configuration.cache.CacheConfig;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.systemservices.shared.ApiException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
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

    @Cacheable(value = CacheConfig.SESSIONS_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require()")
    public List<SessionResponse> listSessions() {
        UUID schoolId = TenantContext.require();
        return sessionRepository.findAllBySchoolId(schoolId).stream().map(SessionResponse::from).toList();
    }

    @CacheEvict(value = CacheConfig.SESSIONS_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require()")
    public SessionResponse createSession(SessionRequest request) {
        UUID schoolId = TenantContext.require();
        AcademicSession session = new AcademicSession();
        session.setSchoolId(schoolId);
        session.setLabel(request.label());
        session.setCurrent(request.current());
        return SessionResponse.from(sessionRepository.save(session));
    }

    @Cacheable(value = CacheConfig.TERMS_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require()")
    public List<TermResponse> listTerms() {
        UUID schoolId = TenantContext.require();
        return termRepository.findAllBySchoolId(schoolId).stream().map(TermResponse::from).toList();
    }

    @CacheEvict(value = CacheConfig.TERMS_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require()")
    public TermResponse createTerm(TermRequest request) {
        UUID schoolId = TenantContext.require();
        AcademicSession session = sessionRepository.findByIdAndSchoolId(request.sessionId(), schoolId)
                .orElseThrow(() -> ApiException.notFound("Session not found"));

        Term term = new Term();
        term.setSchoolId(schoolId);
        term.setSession(session);
        term.setLabel(request.label());
        term.setCurrent(request.current());
        return TermResponse.from(termRepository.save(term));
    }

    @Cacheable(value = CacheConfig.CLASSES_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require()")
    public List<ClassResponse> listClasses() {
        UUID schoolId = TenantContext.require();
        return classRepository.findAllBySchoolIdOrderByLevel(schoolId).stream().map(ClassResponse::from).toList();
    }

    @CacheEvict(value = CacheConfig.CLASSES_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require()")
    public ClassResponse createClass(ClassRequest request) {
        UUID schoolId = TenantContext.require();
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setSchoolId(schoolId);
        schoolClass.setName(request.name());
        schoolClass.setLevel(request.level());
        return ClassResponse.from(classRepository.save(schoolClass));
    }

    @Cacheable(value = CacheConfig.ARMS_CACHE, key = "T(com.schoolmate.systemservices.security.tenant.TenantContext).require() + ':' + #classId")
    public List<ArmResponse> listArms(UUID classId) {
        UUID schoolId = TenantContext.require();
        return armRepository.findAllBySchoolIdAndSchoolClassId(schoolId, classId).stream().map(ArmResponse::from).toList();
    }

    @CacheEvict(value = CacheConfig.ARMS_CACHE, allEntries = true)
    public ArmResponse createArm(ArmRequest request) {
        UUID schoolId = TenantContext.require();
        SchoolClass schoolClass = classRepository.findByIdAndSchoolId(request.classId(), schoolId)
                .orElseThrow(() -> ApiException.notFound("Class not found"));

        ClassArm arm = new ClassArm();
        arm.setSchoolId(schoolId);
        arm.setSchoolClass(schoolClass);
        arm.setName(request.name());
        return ArmResponse.from(armRepository.save(arm));
    }
}
