package com.nexus.nexus_server.common.repository;

import com.nexus.nexus_server.common.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}