package com.moedtfs.backend.repository;

import com.moedtfs.backend.entity.CaseType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseTypeRepository extends JpaRepository<CaseType, String> {
}
