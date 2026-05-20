package com.moedtfs.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String action;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "user_name")
    private String userName;

    private LocalDateTime timestamp;

    @Column(columnDefinition = "TEXT")
    private String details;
}
