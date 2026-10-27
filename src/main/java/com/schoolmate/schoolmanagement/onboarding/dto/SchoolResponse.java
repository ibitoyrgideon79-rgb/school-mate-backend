package com.schoolmate.schoolmanagement.onboarding.dto;

import com.schoolmate.schoolmanagement.onboarding.entity.School;

import java.util.UUID;

public record SchoolResponse(UUID id, String name, String subdomain, String address, String phone, String email) {

    public static SchoolResponse from(School school) {
        return new SchoolResponse(school.getId(), school.getName(), school.getSubdomain(),
                school.getAddress(), school.getPhone(), school.getEmail());
    }
}
