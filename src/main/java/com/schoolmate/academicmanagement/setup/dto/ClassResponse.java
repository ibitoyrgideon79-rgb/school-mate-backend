package com.schoolmate.academicmanagement.setup.dto;

import com.schoolmate.academicmanagement.setup.entity.SchoolClass;

import java.util.UUID;

public record ClassResponse(UUID id, String name, int level) {

    public static ClassResponse from(SchoolClass schoolClass) {
        return new ClassResponse(schoolClass.getId(), schoolClass.getName(), schoolClass.getLevel());
    }
}
