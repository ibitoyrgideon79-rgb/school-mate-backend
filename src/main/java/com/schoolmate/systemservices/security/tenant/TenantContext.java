package com.schoolmate.systemservices.security.tenant;

import com.schoolmate.systemservices.shared.ApiException;

import java.util.UUID;

/**
 * Holds the current request's school id, set by {@link com.schoolmate.systemservices.security.jwt.JwtAuthFilter}.
 *
 * <p>Services on protected endpoints should call {@link #require()} rather than {@link #get()}
 * to guarantee the tenant context is present — a missing context means the request was never
 * authenticated and any query would be incorrectly scoped (or null-scoped).</p>
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT_SCHOOL = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(UUID schoolId) {
        CURRENT_SCHOOL.set(schoolId);
    }

    /** Returns the current school id, or {@code null} if none is set. Prefer {@link #require()} in service code. */
    public static UUID get() {
        return CURRENT_SCHOOL.get();
    }

    /**
     * Returns the current school id or throws {@link ApiException} (401) if none is set.
     * Use this on every authenticated endpoint to fail-fast instead of silently scoping queries to null.
     */
    public static UUID require() {
        UUID schoolId = CURRENT_SCHOOL.get();
        if (schoolId == null) {
            throw ApiException.unauthorized("No tenant context — authentication required");
        }
        return schoolId;
    }

    public static void clear() {
        CURRENT_SCHOOL.remove();
    }
}
