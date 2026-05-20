package com.moedtfs.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "movements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Movement {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne
    @JoinColumn(name = "case_id")
    @JsonIgnore
    private CaseEntity caseEntity;

    @Column(name = "from_office_id")
    private String fromOfficeId;

    @Column(name = "to_office_id")
    private String toOfficeId;

    private LocalDateTime timestamp;

    private String action; // SENT, RECEIVED

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "performed_by_user_id")
    private String performedByUserId;

    @Column(name = "performed_by_user_name")
    private String performedByUserName;
}
