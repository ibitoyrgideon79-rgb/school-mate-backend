package com.schoolmate.academicmanagement.setup.dto;

import com.schoolmate.academicmanagement.setup.entity.AcademicSession;

import java.util.UUID;

public record SessionResponse(UUID id, String label, boolean current) {

    public static SessionResponse from(AcademicSession session) {
        return new SessionResponse(session.getId(), session.getLabel(), session.isCurrent());
    }
}
