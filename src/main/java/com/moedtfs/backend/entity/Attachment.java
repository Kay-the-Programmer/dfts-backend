package com.moedtfs.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "attachments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attachment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne
    @JoinColumn(name = "case_id")
    @JsonIgnore
    private CaseEntity caseEntity;

    private String name;
    private long size;
    private String type;

    @Column(name = "mime_type")
    private String mimeType;

    @Column(columnDefinition = "TEXT")
    private String content; // base64
}
