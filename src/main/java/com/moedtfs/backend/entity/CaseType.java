package com.moedtfs.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "case_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaseType {
    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    private String description;
}
