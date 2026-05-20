package com.moedtfs.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "workflow_steps")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowStep {
    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(name = "role_id")
    private String roleId;

    @ManyToOne
    @JoinColumn(name = "template_id")
    @JsonIgnore
    private WorkflowTemplate template;
}
