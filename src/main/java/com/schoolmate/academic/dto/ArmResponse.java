package com.schoolmate.academic.dto;

import com.schoolmate.academic.entity.ClassArm;

import java.util.UUID;

public record ArmResponse(UUID id, UUID classId, String className, String name) {

    public static ArmResponse from(ClassArm arm) {
        return new ArmResponse(arm.getId(), arm.getSchoolClass().getId(), arm.getSchoolClass().getName(), arm.getName());
    }
}
