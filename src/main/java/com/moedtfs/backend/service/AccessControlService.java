package com.moedtfs.backend.service;

import com.moedtfs.backend.entity.CaseEntity;
import com.moedtfs.backend.entity.FileAccessRequest;
import com.moedtfs.backend.entity.FileEntity;
import com.moedtfs.backend.entity.Movement;
import com.moedtfs.backend.repository.CaseRepository;
import com.moedtfs.backend.repository.FileAccessRequestRepository;
import com.moedtfs.backend.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

/**
 * Single source of truth for "who can see what" on the server.
 *
 * Mirrors the frontend's `visibleFiles` / `visibleCases` predicates exactly, so a
 * malicious client hitting the API directly can never see more than the UI shows:
 *
 *   A non-admin user can access a file IFF
 *     • the file originates from their office, OR
 *     • they have an APPROVED, non-expired, non-revoked access request for it, OR
 *     • the file is associated with a case their office is involved in
 *       (current/origin/destination office, or appears in movement history).
 *
 *   Admin users (anyone with `admin:view`) bypass these checks.
 */
@Service
@RequiredArgsConstructor
public class AccessControlService {

    private final FileAccessRequestRepository accessRequestRepository;
    private final CaseRepository caseRepository;

    /** The current authenticated user, or null if no auth context. */
    public SecurityUser getCurrentUserOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser)) {
            return null;
        }
        return (SecurityUser) auth.getPrincipal();
    }

    /** The current authenticated user. Throws 401 if there is none. */
    public SecurityUser getCurrentUser() {
        SecurityUser user = getCurrentUserOrNull();
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return user;
    }

    public boolean hasPermission(SecurityUser user, String permission) {
        if (user == null) return false;
        return user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(permission));
    }

    public boolean hasPermission(String permission) {
        return hasPermission(getCurrentUserOrNull(), permission);
    }

    public boolean isAdmin() {
        return hasPermission("admin:view");
    }

    public boolean isAdmin(SecurityUser user) {
        return hasPermission(user, "admin:view");
    }

    /** Throws 403 if the current user is not an admin. */
    public void requireAdmin() {
        if (!isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator privileges required");
        }
    }

    /** Throws 403 if the current user lacks the named permission. */
    public void requirePermission(String permission) {
        if (!hasPermission(permission)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Permission required: " + permission);
        }
    }

    /**
     * True if the user currently has an APPROVED, unexpired, unrevoked access
     * request for the given file. Exact same expiry/revoke check used in the
     * frontend's `approvedFileIds` memo.
     */
    public boolean hasApprovedAccess(String userId, String fileId) {
        if (userId == null || fileId == null) return false;
        LocalDateTime now = LocalDateTime.now();
        return accessRequestRepository.findByUserId(userId).stream()
                .anyMatch(r -> fileId.equals(r.getFileId())
                        && r.getStatus() == FileAccessRequest.Status.APPROVED
                        && r.getRevokedAt() == null
                        && (r.getExpiresAt() == null || r.getExpiresAt().isAfter(now)));
    }

    /**
     * True if the user's office has ever touched any case belonging to this file —
     * either by holding it (current/origin/destination office) or by appearing in
     * a movement entry. Matches the frontend `relevantFileIdsFromCases` derivation.
     */
    public boolean fileIsInvolvedWithOffice(String fileId, String officeId) {
        if (fileId == null || officeId == null) return false;
        for (CaseEntity c : caseRepository.findByFileId(fileId)) {
            if (officeId.equals(c.getCurrentOfficeId())) return true;
            if (officeId.equals(c.getOriginatingOfficeId())) return true;
            if (officeId.equals(c.getDestinationOfficeId())) return true;
            if (c.getMovementHistory() != null) {
                for (Movement m : c.getMovementHistory()) {
                    if (officeId.equals(m.getFromOfficeId())) return true;
                    if (officeId.equals(m.getToOfficeId())) return true;
                }
            }
        }
        return false;
    }

    /**
     * The composite predicate. Returns true iff the user is allowed to read this file.
     */
    public boolean canAccessFile(SecurityUser user, FileEntity file) {
        if (file == null || user == null) return false;
        if (isAdmin(user)) return true;
        if (user.getOfficeId() == null) return false;
        if (user.getOfficeId().equals(file.getOriginatingOfficeId())) return true;
        if (hasApprovedAccess(user.getId(), file.getId())) return true;
        return fileIsInvolvedWithOffice(file.getId(), user.getOfficeId());
    }

    /**
     * Same composite predicate for cases. A user can access a case if its file is
     * accessible to them OR their office is directly involved with the case.
     */
    public boolean canAccessCase(SecurityUser user, CaseEntity caseEntity) {
        if (caseEntity == null || user == null) return false;
        if (isAdmin(user)) return true;
        if (user.getOfficeId() == null) return false;
        String office = user.getOfficeId();
        if (office.equals(caseEntity.getCurrentOfficeId())) return true;
        if (office.equals(caseEntity.getOriginatingOfficeId())) return true;
        if (office.equals(caseEntity.getDestinationOfficeId())) return true;
        if (caseEntity.getMovementHistory() != null) {
            for (Movement m : caseEntity.getMovementHistory()) {
                if (office.equals(m.getFromOfficeId())) return true;
                if (office.equals(m.getToOfficeId())) return true;
            }
        }
        return hasApprovedAccess(user.getId(), caseEntity.getFileId());
    }

    public void requireFileAccess(SecurityUser user, FileEntity file) {
        if (!canAccessFile(user, file)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access to this file is restricted");
        }
    }

    public void requireCaseAccess(SecurityUser user, CaseEntity caseEntity) {
        if (!canAccessCase(user, caseEntity)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access to this case is restricted");
        }
    }
}
