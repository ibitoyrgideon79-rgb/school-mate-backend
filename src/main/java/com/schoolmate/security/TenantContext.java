package com.schoolmate.security;

import java.util.UUID;

/** Holds the current request's school id, set by {@link JwtAuthFilter}. */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT_SCHOOL = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(UUID schoolId) {
        CURRENT_SCHOOL.set(schoolId);
    }

    public static UUID get() {
        return CURRENT_SCHOOL.get();
    }

    public static void clear() {
        CURRENT_SCHOOL.remove();
    }
}
