package com.schoolmate.auth.dto;

import com.schoolmate.auth.entity.User;
import com.schoolmate.common.Role;

import java.util.UUID;

public record AuthResponse(String token, String refreshToken, UUID userId, UUID schoolId, String fullName, String email, Role role) {

    public static AuthResponse of(String token, String refreshToken, User user) {
        return new AuthResponse(token, refreshToken, user.getId(), user.getSchoolId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
