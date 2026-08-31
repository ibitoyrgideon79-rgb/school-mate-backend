package com.schoolmate.common;

import java.util.UUID;

/** Implemented by every entity that belongs to a single school. */
public interface TenantScoped {
    UUID getSchoolId();
}
