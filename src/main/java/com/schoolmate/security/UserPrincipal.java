package com.schoolmate.security;

import com.schoolmate.common.Role;

import java.util.UUID;

public record UserPrincipal(UUID userId, UUID schoolId, String email, Role role) {
}
