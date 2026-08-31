package com.schoolmate.attendance.entity;

import com.schoolmate.attendance.enums.AttendanceStatus;
import com.schoolmate.common.BaseEntity;
import com.schoolmate.common.TenantScoped;
import com.schoolmate.student.entity.Student;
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
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "attendance_records", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "date"}))
public class AttendanceRecord extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

    @ManyToOne(fetch = FetchType.LAZY)
    private Student student;

    @Column(nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttendanceStatus status;

    private String remarks;
}
