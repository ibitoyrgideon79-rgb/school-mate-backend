package com.schoolmate.systemservices.shared;

import java.util.UUID;

/** Implemented by every entity that belongs to a single school. */
public interface TenantScoped {
    UUID getSchoolId();
}
