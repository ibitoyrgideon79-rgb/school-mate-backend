package com.schoolmate.academicmanagement.setup.service;

import com.schoolmate.academicmanagement.setup.dto.ArmRequest;
import com.schoolmate.academicmanagement.setup.dto.TermRequest;
import com.schoolmate.academicmanagement.setup.entity.AcademicSession;
import com.schoolmate.academicmanagement.setup.entity.ClassArm;
import com.schoolmate.academicmanagement.setup.entity.SchoolClass;
import com.schoolmate.academicmanagement.setup.entity.Term;
import com.schoolmate.academicmanagement.setup.repository.AcademicSessionRepository;
import com.schoolmate.academicmanagement.setup.repository.ClassArmRepository;
import com.schoolmate.academicmanagement.setup.repository.SchoolClassRepository;
import com.schoolmate.academicmanagement.setup.repository.TermRepository;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.systemservices.shared.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AcademicServiceTest {

    @Mock
    private AcademicSessionRepository sessionRepository;
    @Mock
    private TermRepository termRepository;
    @Mock
    private SchoolClassRepository classRepository;
    @Mock
    private ClassArmRepository armRepository;

    private AcademicService academicService;
    private final UUID schoolId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        academicService = new AcademicService(sessionRepository, termRepository, classRepository, armRepository);
        TenantContext.set(schoolId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void createTerm_rejectsCrossTenantSession() {
        UUID otherSessionId = UUID.randomUUID();
        when(sessionRepository.findByIdAndSchoolId(otherSessionId, schoolId)).thenReturn(Optional.empty());

        TermRequest request = new TermRequest(otherSessionId, "First Term", true);

        assertThatThrownBy(() -> academicService.createTerm(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Session not found");
    }

    @Test
    void createArm_rejectsCrossTenantClass() {
        UUID otherClassId = UUID.randomUUID();
        when(classRepository.findByIdAndSchoolId(otherClassId, schoolId)).thenReturn(Optional.empty());

        ArmRequest request = new ArmRequest(otherClassId, "Gold");

        assertThatThrownBy(() -> academicService.createArm(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Class not found");
    }

    @Test
    void createArm_savesScopedToSchool() {
        UUID classId = UUID.randomUUID();
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setId(classId);
        schoolClass.setSchoolId(schoolId);
        schoolClass.setName("JSS 1");

        when(classRepository.findByIdAndSchoolId(classId, schoolId)).thenReturn(Optional.of(schoolClass));
        when(armRepository.save(any(ClassArm.class))).thenAnswer(inv -> inv.getArgument(0));

        ArmRequest request = new ArmRequest(classId, "Diamond");
        var response = academicService.createArm(request);

        assertThat(response.name()).isEqualTo("Diamond");

        ArgumentCaptor<ClassArm> captor = ArgumentCaptor.forClass(ClassArm.class);
        verify(armRepository).save(captor.capture());
        assertThat(captor.getValue().getSchoolId()).isEqualTo(schoolId);
    }
}
