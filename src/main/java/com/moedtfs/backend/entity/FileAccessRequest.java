package com.moedtfs.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "file_access_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileAccessRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "file_id", nullable = false)
    private String fileId;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "user_name")
    private String userName;

    @Column(columnDefinition = "TEXT")
    private String reason;

    private LocalDateTime requestTimestamp;

    @Enumerated(EnumType.STRING)
    private Status status;

    private String reviewedBy;
    private String reviewedByName;
    private LocalDateTime reviewedTimestamp;

    private LocalDateTime expiresAt;
    private LocalDateTime revokedAt;

    public enum Status {
        PENDING, APPROVED, REJECTED, REVOKED
    }
}
