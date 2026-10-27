package com.schoolmate.academicmanagement.setup.dto;

import com.schoolmate.academicmanagement.setup.entity.ClassArm;

import java.util.UUID;

public record ArmResponse(UUID id, UUID classId, String className, String name) {

    public static ArmResponse from(ClassArm arm) {
        return new ArmResponse(arm.getId(), arm.getSchoolClass().getId(), arm.getSchoolClass().getName(), arm.getName());
    }
}
