package com.moedtfs.backend.service;

import com.moedtfs.backend.entity.CaseEntity;
import com.moedtfs.backend.entity.Comment;
import com.moedtfs.backend.entity.Movement;
import com.moedtfs.backend.entity.User;
import com.moedtfs.backend.repository.CaseRepository;
import com.moedtfs.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.moedtfs.backend.security.SecurityUser;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CaseService {
    private final CaseRepository caseRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final AccessControlService accessControl;

    public List<CaseEntity> getAllCases() {
        SecurityUser user = accessControl.getCurrentUserOrNull();
        if (user == null) return List.of();
        if (accessControl.isAdmin(user)) {
            return caseRepository.findAll();
        }
        if (user.getOfficeId() == null) return List.of();

        // Office-scoped query first (fast path), then layer on cases the user can see
        // via approved file-access requests. Deduplicate by case ID.
        List<CaseEntity> officeCases = caseRepository.findCasesForOffice(user.getOfficeId());
        java.util.Map<String, CaseEntity> byId = new java.util.LinkedHashMap<>();
        officeCases.forEach(c -> byId.put(c.getId(), c));

        // Add cases for files the user has an approved access request for.
        for (CaseEntity c : caseRepository.findAll()) {
            if (byId.containsKey(c.getId())) continue;
            if (accessControl.hasApprovedAccess(user.getId(), c.getFileId())) {
                byId.put(c.getId(), c);
            }
        }
        return new java.util.ArrayList<>(byId.values());
    }

    /**
     * Public, access-aware lookup. Returns 403 if the caller can't see this case.
     * Internal call sites that have already authenticated the actor (send/receive
     * /approve/etc.) should use {@link #findCaseInternal(String)} instead.
     */
    public CaseEntity getCaseById(String id) {
        CaseEntity c = caseRepository.findById(id).orElse(null);
        if (c == null) return null;
        accessControl.requireCaseAccess(accessControl.getCurrentUser(), c);
        return c;
    }

    /** Internal lookup that skips the access check. Use only after explicit authorization. */
    CaseEntity findCaseInternal(String id) {
        return caseRepository.findById(id).orElse(null);
    }

    public List<CaseEntity> getCasesInOffice(String officeId) {
        return caseRepository.findByCurrentOfficeId(officeId);
    }

    public CaseEntity saveCase(CaseEntity caseEntity, String userId, String userName) {
        if (caseEntity.getCreatedAt() == null) {
            caseEntity.setCreatedAt(LocalDateTime.now());
        }
        
        Movement movement = Movement.builder()
                .caseEntity(caseEntity)
                .fromOfficeId(caseEntity.getOriginatingOfficeId())
                .toOfficeId(caseEntity.getOriginatingOfficeId())
                .timestamp(LocalDateTime.now())
                .action("CREATED")
                .performedByUserId(userId)
                .performedByUserName(userName)
                .build();
        
        if (caseEntity.getMovementHistory() == null) {
            caseEntity.setMovementHistory(new java.util.ArrayList<>());
        }
        caseEntity.getMovementHistory().add(movement);

        if (caseEntity.getCreatedAt() == null) {
            caseEntity.setCreatedAt(LocalDateTime.now());
        }
        caseEntity.setCreatedByUserId(userId);
        caseEntity.setCreatedByUserName(userName);
        CaseEntity saved = caseRepository.save(caseEntity);
        auditLogService.log("CASE_CREATED", userId, userName, "Created case " + saved.getCaseNumber());
        return saved;
    }

    public CaseEntity updateCase(String id, CaseEntity incoming, String userId, String userName) {
        CaseEntity existing = getCaseById(id);
        if (existing == null) return null;

        // Update allowed fields
        existing.setTitle(incoming.getTitle());
        existing.setDetails(incoming.getDetails());
        if (incoming.getAttachments() != null) {
            existing.getAttachments().clear();
            incoming.getAttachments().forEach(a -> {
                a.setCaseEntity(existing);
                existing.getAttachments().add(a);
            });
        }
        // Promote draft to IN_TRAY if status is provided and different.
        // We deliberately do NOT add a SUBMITTED movement here: movement history
        // tracks spatial changes (office-to-office). A draft becoming IN_TRAY is
        // a state change at the same office, already covered by the audit log.
        if (incoming.getStatus() != null && incoming.getStatus() != existing.getStatus()) {
            existing.setStatus(incoming.getStatus());
        }

        CaseEntity saved = caseRepository.save(existing);
        auditLogService.log("CASE_UPDATED", userId, userName, "Updated case " + saved.getCaseNumber());
        return saved;
    }

    public void deleteCase(String id, String userId, String userName) {
        CaseEntity existing = getCaseById(id);
        if (existing != null) {
            auditLogService.log("CASE_DELETED", userId, userName, "Deleted draft case " + existing.getCaseNumber());
            caseRepository.deleteById(id);
        }
    }

    public CaseEntity sendCase(String caseId, String destinationOfficeId, String userId, String userName) {
        CaseEntity c = getCaseById(caseId);
        if (c == null) return null;
        if (c.getStatus() == CaseEntity.CaseStatus.COMPLETED) return null;

        Movement movement = Movement.builder()
                .caseEntity(c)
                .fromOfficeId(c.getCurrentOfficeId())
                .toOfficeId(destinationOfficeId)
                .timestamp(LocalDateTime.now())
                .action("SENT")
                .performedByUserId(userId)
                .performedByUserName(userName)
                .build();

        c.setStatus(CaseEntity.CaseStatus.IN_TRANSIT);
        c.setDestinationOfficeId(destinationOfficeId);
        c.getMovementHistory().add(movement);

        CaseEntity saved = caseRepository.save(c);
        auditLogService.log("CASE_SENT", userId, userName, "Case " + saved.getCaseNumber() + " sent to office " + destinationOfficeId);

        // Notify all users in the destination office
        List<User> destinationUsers = userRepository.findByOfficeId(destinationOfficeId);
        destinationUsers.forEach(user -> notificationService.createNotification(
                user.getId(),
                saved.getId(),
                "Case \"" + saved.getCaseNumber() + "\" has been sent to your office for action."
        ));

        return saved;
    }

    public CaseEntity receiveCase(String caseId, String notes, String userId, String userName) {
        CaseEntity c = getCaseById(caseId);
        if (c == null || c.getDestinationOfficeId() == null) return null;

        String oldOffice = c.getCurrentOfficeId();
        String newOffice = c.getDestinationOfficeId();

        Movement movement = Movement.builder()
                .caseEntity(c)
                .fromOfficeId(oldOffice)
                .toOfficeId(newOffice)
                .timestamp(LocalDateTime.now())
                .action("RECEIVED")
                .notes(notes)
                .performedByUserId(userId)
                .performedByUserName(userName)
                .build();

        c.setStatus(CaseEntity.CaseStatus.IN_TRAY);
        c.setCurrentOfficeId(newOffice);
        c.setDestinationOfficeId(null);
        c.getMovementHistory().add(movement);

        CaseEntity saved = caseRepository.save(c);
        auditLogService.log("CASE_RECEIVED", userId, userName, "Case " + saved.getCaseNumber() + " received at office " + newOffice);
        return saved;
    }

    /**
     * If the case is sitting IN_TRANSIT to the actor's office, take ownership
     * before the action runs. Without this, an approve/reject/complete that
     * skips the explicit Receive step leaves currentOfficeId on the sending
     * office, and the case never appears in the acting office's OUT tray.
     *
     * Mirrors what receiveCase() does, but as part of the action flow.
     */
    private void claimOwnershipIfNeeded(CaseEntity c, String userId, String userName) {
        if (c.getStatus() != CaseEntity.CaseStatus.IN_TRANSIT) return;
        if (c.getDestinationOfficeId() == null) return;

        User actor = userRepository.findById(userId).orElse(null);
        if (actor == null || actor.getOfficeId() == null) return;
        if (!actor.getOfficeId().equals(c.getDestinationOfficeId())) return;

        String fromOffice = c.getCurrentOfficeId();
        String toOffice = c.getDestinationOfficeId();

        Movement received = Movement.builder()
                .caseEntity(c)
                .fromOfficeId(fromOffice)
                .toOfficeId(toOffice)
                .timestamp(LocalDateTime.now())
                .action("RECEIVED")
                .notes("Auto-received on action")
                .performedByUserId(userId)
                .performedByUserName(userName)
                .build();
        c.getMovementHistory().add(received);

        c.setCurrentOfficeId(toOffice);
        c.setDestinationOfficeId(null);
    }

    public CaseEntity approveCase(String caseId, String notes, String userId, String userName) {
        CaseEntity c = getCaseById(caseId);
        if (c == null) return null;
        if (c.getStatus() == CaseEntity.CaseStatus.COMPLETED) return null;

        claimOwnershipIfNeeded(c, userId, userName);

        Movement movement = Movement.builder()
                .caseEntity(c)
                .fromOfficeId(c.getCurrentOfficeId())
                .toOfficeId(c.getCurrentOfficeId())
                .timestamp(LocalDateTime.now())
                .action("APPROVED")
                .notes(notes)
                .performedByUserId(userId)
                .performedByUserName(userName)
                .build();

        c.setStatus(CaseEntity.CaseStatus.APPROVED);
        c.getMovementHistory().add(movement);
        
        CaseEntity saved = caseRepository.save(c);
        auditLogService.log("CASE_APPROVED", userId, userName, "Case " + saved.getCaseNumber() + " approved. Notes: " + notes);

        // Notify users in the originating office
        List<User> originatingUsers = userRepository.findByOfficeId(saved.getOriginatingOfficeId());
        originatingUsers.forEach(user -> notificationService.createNotification(
                user.getId(),
                saved.getId(),
                "Case \"" + saved.getCaseNumber() + "\" has been APPROVED by " + saved.getCurrentOfficeId() + "."
        ));

        // Direct notification to creator
        if (saved.getCreatedByUserId() != null) {
            notificationService.createNotification(
                    saved.getCreatedByUserId(),
                    saved.getId(),
                    "Your case \"" + saved.getCaseNumber() + "\" has been APPROVED by " + saved.getCurrentOfficeId() + "."
            );
        }

        return saved;
    }

    public CaseEntity rejectCase(String caseId, String notes, String userId, String userName) {
        CaseEntity c = getCaseById(caseId);
        if (c == null) return null;
        if (c.getStatus() == CaseEntity.CaseStatus.COMPLETED) return null;

        claimOwnershipIfNeeded(c, userId, userName);

        Movement movement = Movement.builder()
                .caseEntity(c)
                .fromOfficeId(c.getCurrentOfficeId())
                .toOfficeId(c.getCurrentOfficeId())
                .timestamp(LocalDateTime.now())
                .action("REJECTED")
                .notes(notes)
                .performedByUserId(userId)
                .performedByUserName(userName)
                .build();

        c.setStatus(CaseEntity.CaseStatus.REJECTED);
        c.getMovementHistory().add(movement);

        CaseEntity saved = caseRepository.save(c);
        auditLogService.log("CASE_REJECTED", userId, userName, "Case " + saved.getCaseNumber() + " rejected. Reason: " + notes);

        // Notify users in the originating office
        List<User> originatingUsers = userRepository.findByOfficeId(saved.getOriginatingOfficeId());
        originatingUsers.forEach(user -> notificationService.createNotification(
                user.getId(),
                saved.getId(),
                "Case \"" + saved.getCaseNumber() + "\" has been REJECTED by " + saved.getCurrentOfficeId() + ". Reason: " + notes
        ));

        // Direct notification to creator
        if (saved.getCreatedByUserId() != null) {
            notificationService.createNotification(
                    saved.getCreatedByUserId(),
                    saved.getId(),
                    "Your case \"" + saved.getCaseNumber() + "\" has been REJECTED by " + saved.getCurrentOfficeId() + ". Reason: " + notes
            );
        }

        return saved;
    }

    public CaseEntity completeCase(String caseId, String notes, String userId, String userName) {
        CaseEntity c = getCaseById(caseId);
        if (c == null) return null;
        if (c.getStatus() == CaseEntity.CaseStatus.COMPLETED) return null;

        claimOwnershipIfNeeded(c, userId, userName);

        c.setStatus(CaseEntity.CaseStatus.COMPLETED);

        Movement movement = Movement.builder()
                .caseEntity(c)
                .fromOfficeId(c.getCurrentOfficeId())
                .toOfficeId(c.getCurrentOfficeId())
                .timestamp(LocalDateTime.now())
                .action("COMPLETED")
                .notes(notes)
                .performedByUserId(userId)
                .performedByUserName(userName)
                .build();
        
        c.getMovementHistory().add(movement);

        CaseEntity saved = caseRepository.save(c);
        auditLogService.log("CASE_COMPLETED", userId, userName, "Case " + saved.getCaseNumber() + " completed. Notes: " + notes);
        return saved;
    }

    public CaseEntity addComment(String caseId, String userId, String userName, String content) {
        CaseEntity c = getCaseById(caseId);
        if (c == null) return null;

        String initials = java.util.Arrays.stream(userName.split("\\s+"))
                .filter(s -> !s.isEmpty())
                .map(s -> String.valueOf(s.charAt(0)).toUpperCase())
                .limit(2)
                .collect(java.util.stream.Collectors.joining());

        Comment comment = Comment.builder()
                .caseEntity(c)
                .userId(userId)
                .userName(userName)
                .userInitials(initials)
                .content(content)
                .timestamp(LocalDateTime.now())
                .build();

        if (c.getComments() == null) {
            c.setComments(new java.util.ArrayList<>());
        }
        c.getComments().add(comment);

        return caseRepository.save(c);
    }
}
