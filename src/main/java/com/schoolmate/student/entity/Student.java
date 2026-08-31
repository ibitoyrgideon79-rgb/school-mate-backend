package com.schoolmate.student.entity;

import com.schoolmate.academic.entity.ClassArm;
import com.schoolmate.common.BaseEntity;
import com.schoolmate.common.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "students")
public class Student extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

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
