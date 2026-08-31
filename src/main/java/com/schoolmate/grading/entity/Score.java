package com.schoolmate.grading.entity;

import com.schoolmate.academic.entity.Term;
import com.schoolmate.common.BaseEntity;
import com.schoolmate.common.TenantScoped;
import com.schoolmate.student.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** A student's continuous assessment + exam score for one subject, in one term. */
@Getter
@Setter
@Entity
@Table(name = "scores", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "subject_id", "term_id"}))
public class Score extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

    @ManyToOne(fetch = FetchType.LAZY)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    private Term term;

    /** Out of 40. */
    private BigDecimal caScore;

    /** Out of 60. */
    private BigDecimal examScore;
}
