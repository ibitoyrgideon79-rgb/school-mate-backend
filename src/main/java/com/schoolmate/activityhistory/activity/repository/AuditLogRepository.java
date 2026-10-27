package com.schoolmate.activityhistory.activity.repository;

import com.schoolmate.activityhistory.activity.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    Page<AuditLog> findAllBySchoolIdOrderByCreatedAtDesc(UUID schoolId, Pageable pageable);
}
