package com.schoolmate.school.dto;

import com.schoolmate.school.entity.School;

import java.util.UUID;

public record SchoolResponse(UUID id, String name, String subdomain, String address, String phone, String email) {

    public static SchoolResponse from(School school) {
        return new SchoolResponse(school.getId(), school.getName(), school.getSubdomain(),
                school.getAddress(), school.getPhone(), school.getEmail());
    }
}
