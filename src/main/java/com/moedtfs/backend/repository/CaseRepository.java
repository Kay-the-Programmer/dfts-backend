package com.moedtfs.backend.repository;

import com.moedtfs.backend.entity.CaseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CaseRepository extends JpaRepository<CaseEntity, String> {
    List<CaseEntity> findByCurrentOfficeId(String officeId);
    List<CaseEntity> findByOriginatingOfficeId(String officeId);
    List<CaseEntity> findByFileId(String fileId);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT c FROM CaseEntity c LEFT JOIN c.movementHistory m WHERE " +
            "c.currentOfficeId = :officeId OR " +
            "c.originatingOfficeId = :officeId OR " +
            "c.destinationOfficeId = :officeId OR " +
            "m.fromOfficeId = :officeId OR " +
            "m.toOfficeId = :officeId")
    List<CaseEntity> findCasesForOffice(@Param("officeId") String officeId);
}
