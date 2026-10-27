package com.schoolmate.authentication.login.dto;

import com.schoolmate.authentication.user.entity.UserAccountEntity;
import com.schoolmate.systemservices.shared.Role;

import java.util.UUID;

public record LoginResponseDto(String token, String refreshToken, UUID userId, UUID schoolId, String fullName, String email, Role role) {

    public static LoginResponseDto of(String token, String refreshToken, UserAccountEntity user) {
        return new LoginResponseDto(token, refreshToken, user.getId(), user.getSchoolId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
