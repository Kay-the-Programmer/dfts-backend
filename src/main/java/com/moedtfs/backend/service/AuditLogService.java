package com.moedtfs.backend.service;

import com.moedtfs.backend.entity.AuditLogEvent;
import com.moedtfs.backend.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogService {
    private final AuditLogRepository auditLogRepository;

    public void log(String action, String userId, String userName, String details) {
        AuditLogEvent event = AuditLogEvent.builder()
                .action(action)
                .userId(userId)
                .userName(userName)
                .details(details)
                .timestamp(LocalDateTime.now())
                .build();
        auditLogRepository.save(event);
    }

    public void log(String action, org.springframework.security.core.Authentication auth, String details) {
        String email = auth.getName();
        // Since we don't have the full name in the Principal easily, we use email as both ID and Name for system logs
        // or we could just use email. For better detail, we'll use email.
        log(action, email, email, details);
    }

    public List<AuditLogEvent> getAllLogs() {
        return auditLogRepository.findAll();
    }
}
