package com.schoolmate.studentmanagement.records.entity;

import com.schoolmate.academicmanagement.setup.entity.ClassArm;
import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "students")
public class Student extends TenantAwareBaseEntity {

    @Column(nullable = false, unique = true)
    private String admissionNumber;

    @Column(nullable = false)
    private String fullName;

    private LocalDate dateOfBirth;

    private String gender;

    @ManyToOne(fetch = FetchType.LAZY)
    private ClassArm classArm;

    private String guardianName;

    private String guardianPhone;

    private String guardianEmail;

    private boolean active = true;
}
