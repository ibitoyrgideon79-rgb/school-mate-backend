package com.schoolmate.grading.dto;

import com.schoolmate.grading.entity.Subject;

import java.util.UUID;

public record SubjectResponse(UUID id, String name, String code) {

    public static SubjectResponse from(Subject subject) {
        return new SubjectResponse(subject.getId(), subject.getName(), subject.getCode());
    }
}
