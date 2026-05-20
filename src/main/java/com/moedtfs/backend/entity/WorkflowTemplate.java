package com.moedtfs.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "workflow_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowTemplate {
    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(name = "case_type_id")
    private String caseTypeId;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkflowStep> steps;
}
