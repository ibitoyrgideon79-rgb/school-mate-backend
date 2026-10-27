package com.schoolmate.resultsmanagement.results.entity;

import com.schoolmate.academicmanagement.setup.entity.Term;
import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import com.schoolmate.studentmanagement.records.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** A student's continuous assessment + exam score for one subject, in one term. */
@Getter
@Setter
@Entity
@Table(name = "scores", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "subject_id", "term_id"}))
public class Score extends TenantAwareBaseEntity {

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
