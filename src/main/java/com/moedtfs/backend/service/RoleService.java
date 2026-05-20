package com.moedtfs.backend.service;

import com.moedtfs.backend.entity.Role;
import com.moedtfs.backend.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleService {
    private final RoleRepository roleRepository;
    private final AuditLogService auditLogService;

    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    public Role getRoleById(String id) {
        return roleRepository.findById(id).orElse(null);
    }

    public Role saveRole(Role role) {
        boolean isNew = !roleRepository.existsById(role.getId());
        Role saved = roleRepository.save(role);
        
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            String action = isNew ? "ROLE_CREATED" : "ROLE_UPDATED";
            auditLogService.log(action, auth, "Role: " + role.getName() + " (" + role.getId() + ")");
        }
        
        return saved;
    }

    public void deleteRole(String id) {
        Role role = getRoleById(id);
        if (role != null) {
            roleRepository.deleteById(id);
            org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null) {
                auditLogService.log("ROLE_DELETED", auth, "Role: " + role.getName() + " (" + id + ")");
            }
        }
    }
}
