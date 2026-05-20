package com.moedtfs.backend.service;

import com.moedtfs.backend.entity.Office;
import com.moedtfs.backend.repository.OfficeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OfficeService {
    private final OfficeRepository officeRepository;
    private final AuditLogService auditLogService;

    public List<Office> getAllOffices() {
        return officeRepository.findAll();
    }

    public Office getOfficeById(String id) {
        return officeRepository.findById(id).orElse(null);
    }

    public Office saveOffice(Office office) {
        boolean isNew = !officeRepository.existsById(office.getId());
        Office saved = officeRepository.save(office);
        
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            String action = isNew ? "OFFICE_CREATED" : "OFFICE_UPDATED";
            auditLogService.log(action, auth, "Office: " + office.getName() + " (" + office.getId() + ")");
        }
        
        return saved;
    }

    public void deleteOffice(String id) {
        Office office = getOfficeById(id);
        if (office != null) {
            officeRepository.deleteById(id);
            org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null) {
                auditLogService.log("OFFICE_DELETED", auth, "Office: " + office.getName() + " (" + id + ")");
            }
        }
    }
}
