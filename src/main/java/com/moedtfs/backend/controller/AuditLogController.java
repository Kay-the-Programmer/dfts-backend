package com.moedtfs.backend.controller;

import com.moedtfs.backend.entity.AuditLogEvent;
import com.moedtfs.backend.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuditLogController {
    private final AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<List<AuditLogEvent>> getAllLogs() {
        return ResponseEntity.ok(auditLogService.getAllLogs());
    }
}
