package com.moedtfs.backend.repository;

import com.moedtfs.backend.entity.Office;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfficeRepository extends JpaRepository<Office, String> {
}
