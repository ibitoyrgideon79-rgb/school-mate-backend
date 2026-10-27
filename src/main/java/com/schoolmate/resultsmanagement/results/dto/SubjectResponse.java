package com.schoolmate.resultsmanagement.results.dto;

import com.schoolmate.resultsmanagement.results.entity.Subject;

import java.util.UUID;

public record SubjectResponse(UUID id, String name, String code) {

    public static SubjectResponse from(Subject subject) {
        return new SubjectResponse(subject.getId(), subject.getName(), subject.getCode());
    }
}
