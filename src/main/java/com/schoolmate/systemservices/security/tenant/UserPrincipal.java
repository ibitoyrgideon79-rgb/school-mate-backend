package com.schoolmate.systemservices.security.tenant;

import com.schoolmate.systemservices.shared.Role;

import java.util.UUID;

public record UserPrincipal(UUID userId, UUID schoolId, String email, Role role) {
}
