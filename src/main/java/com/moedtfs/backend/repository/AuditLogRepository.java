package com.moedtfs.backend.repository;

import com.moedtfs.backend.entity.AuditLogEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLogEvent, String> {
}
