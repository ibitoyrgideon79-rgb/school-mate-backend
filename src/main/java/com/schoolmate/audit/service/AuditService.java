package com.schoolmate.audit.service;

import com.schoolmate.audit.dto.AuditLogResponse;
import com.schoolmate.audit.entity.AuditLog;
import com.schoolmate.audit.repository.AuditLogRepository;
import com.schoolmate.common.PagedResponse;
import com.schoolmate.security.TenantContext;
import com.schoolmate.security.UserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Records who did what, for accountability and NDPR-style traceability over student data changes. */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /** For requests already carrying a resolved tenant + authenticated user (the normal case — everything past login). */
    public void log(String action, String entityType, UUID entityId, String details) {
        log(TenantContext.get(), currentUserId(), action, entityType, entityId, details);
    }

    /** For contexts with no tenant/auth resolved on the request yet, e.g. login itself. */
    public void log(UUID schoolId, UUID userId, String action, String entityType, UUID entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setSchoolId(schoolId);
        entry.setUserId(userId);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }

    public PagedResponse<AuditLogResponse> list(int page, int size) {
        var result = auditLogRepository.findAllBySchoolIdOrderByCreatedAtDesc(
                TenantContext.get(), PageRequest.of(page, size, Sort.unsorted())
        ).map(AuditLogResponse::from);
        return PagedResponse.from(result);
    }

    private UUID currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal.userId();
        }
        return null;
    }
}
