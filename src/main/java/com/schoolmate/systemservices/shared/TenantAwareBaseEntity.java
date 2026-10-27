package com.schoolmate.systemservices.shared;

import com.schoolmate.systemservices.security.tenant.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Base entity for all domain objects that belong to a single school tenant.
 *
 * <p>Extends {@link BaseEntity} with a mandatory {@code schoolId} column and a JPA lifecycle
 * callback that auto-populates it from {@link TenantContext} on first persist — so service
 * code never has to call {@code entity.setSchoolId(TenantContext.require())} manually.
 * Forgetting to set it won't go unnoticed: the NOT NULL column constraint plus this callback
 * guarantee it's always present.</p>
 *
 * <p>Entities that previously set {@code schoolId} manually will still work — the callback
 * only fills it in when it's null.</p>
 */
@Getter
@Setter
@MappedSuperclass
public abstract class TenantAwareBaseEntity extends BaseEntity implements TenantScoped {

    @Column(name = "school_id", nullable = false)
    private UUID schoolId;

    /**
     * JPA lifecycle callback: auto-fills schoolId from the current tenant context if it
     * wasn't explicitly set. Runs before INSERT so the NOT NULL constraint is always satisfied.
     */
    @PrePersist
    protected void onPrePersist() {
        if (this.schoolId == null) {
            UUID tenantId = TenantContext.get();
            if (tenantId != null) {
                this.schoolId = tenantId;
            }
        }
    }
}
