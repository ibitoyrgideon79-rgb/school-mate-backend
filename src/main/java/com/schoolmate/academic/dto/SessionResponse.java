package com.schoolmate.academic.dto;

import com.schoolmate.academic.entity.AcademicSession;

import java.util.UUID;

public record SessionResponse(UUID id, String label, boolean current) {

    public static SessionResponse from(AcademicSession session) {
        return new SessionResponse(session.getId(), session.getLabel(), session.isCurrent());
    }
}
