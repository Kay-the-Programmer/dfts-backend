package com.moedtfs.backend.repository;

import com.moedtfs.backend.entity.WorkflowTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowTemplateRepository extends JpaRepository<WorkflowTemplate, String> {
}
