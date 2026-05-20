package com.moedtfs.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "cases")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "file_id")
    private String fileId;

    @Column(name = "case_number", unique = true)
    private String caseNumber;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Column(name = "originating_office_id")
    private String originatingOfficeId;

    @Column(name = "current_office_id")
    private String currentOfficeId;

    @Column(name = "destination_office_id")
    private String destinationOfficeId;

    @Enumerated(EnumType.STRING)
    private CaseStatus status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Movement> movementHistory;

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Attachment> attachments;

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Comment> comments;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by_id")
    private String deletedById;

    @Column(name = "deleted_by_name")
    private String deletedByName;

    @Column(name = "created_by_user_id")
    private String createdByUserId;

    @Column(name = "created_by_user_name")
    private String createdByUserName;

    public enum CaseStatus {
        DRAFT, IN_TRAY, IN_TRANSIT, APPROVED, REJECTED, COMPLETED
    }
}
