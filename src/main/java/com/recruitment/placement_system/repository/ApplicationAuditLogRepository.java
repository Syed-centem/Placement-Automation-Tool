package com.recruitment.placement_system.repository;

import com.recruitment.placement_system.entity.ApplicationAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationAuditLogRepository extends JpaRepository<ApplicationAuditLog, Long> {
    List<ApplicationAuditLog> findByDriveIdOrderByCreatedAtDesc(Long driveId);
    List<ApplicationAuditLog> findByApplicationIdOrderByCreatedAtDesc(int applicationId);
}
