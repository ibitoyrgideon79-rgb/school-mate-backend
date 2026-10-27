package com.schoolmate.attendancesystem.student.entity;

import com.schoolmate.attendancesystem.student.enums.AttendanceStatus;
import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import com.schoolmate.studentmanagement.records.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "attendance_records", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "date"}))
public class AttendanceRecord extends TenantAwareBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    private Student student;

    @Column(nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttendanceStatus status;

    private String remarks;
}
