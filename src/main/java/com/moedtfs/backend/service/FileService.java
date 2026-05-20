package com.moedtfs.backend.service;

import com.moedtfs.backend.entity.CaseEntity;
import com.moedtfs.backend.entity.FileEntity;
import com.moedtfs.backend.repository.CaseRepository;
import com.moedtfs.backend.repository.FileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FileService {
    private final FileRepository fileRepository;
    private final CaseRepository caseRepository;
    private final AuditLogService auditLogService;
    private final AccessControlService accessControl;

    /**
     * The access rule says files are *visible* to everyone (metadata only) but
     * *accessible* (case content) only with approval. FileDto is metadata-only
     * — title, subject, originating office, dates, tags. Safe to expose. The
     * real gate is on /api/cases, which IS filtered by AccessControlService.
     *
     * Returning the full list here is what powers the frontend's "Other
     * Departments" tab: the user must be able to see a file exists in order
     * to request access to it.
     */
    public List<FileEntity> getAllFiles() {
        return fileRepository.findAll();
    }

    /**
     * Metadata lookup — also unrestricted (consistent with getAllFiles). The
     * value here is metadata only; case content is gated separately on /api/cases.
     */
    public FileEntity getFileById(String id) {
        return fileRepository.findById(id).orElse(null);
    }

    public FileEntity saveFile(FileEntity file, String userId, String userName) {
        FileEntity savedFile = fileRepository.save(file);
        auditLogService.log("FILE_CREATED", userId, userName, "Created file '" + savedFile.getTitle() + "'.");
        return savedFile;
    }

    /**
     * Soft-delete (move to recycle bin). Only the file's originating office or
     * an admin may delete — a stranger viewing metadata cannot wipe out someone
     * else's file just because they know its ID.
     */
    public void deleteFile(String id, String userId, String userName) {
        FileEntity file = fileRepository.findById(id).orElse(null);
        if (file == null) return;

        var actor = accessControl.getCurrentUser();
        boolean isOwner = actor.getOfficeId() != null
                && actor.getOfficeId().equals(file.getOriginatingOfficeId());
        if (!isOwner && !accessControl.isAdmin(actor)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "Only the originating office or an administrator can delete this file");
        }

        file.setDeletedAt(java.time.LocalDateTime.now());
        file.setDeletedById(userId);
        file.setDeletedByName(userName);
        fileRepository.save(file);

        List<CaseEntity> cases = caseRepository.findByFileId(id);
        for (CaseEntity c : cases) {
            c.setDeletedAt(java.time.LocalDateTime.now());
            c.setDeletedById(userId);
            c.setDeletedByName(userName);
            caseRepository.save(c);
        }

        auditLogService.log("FILE_DELETED", userId, userName, "Moved file '" + file.getTitle() + "' to recycle bin.");
    }

    /** Restore from recycle bin — same authorization as delete. */
    public void restoreFile(String id, String userId, String userName) {
        FileEntity file = fileRepository.findById(id).orElse(null);
        if (file == null) return;

        var actor = accessControl.getCurrentUser();
        boolean isOwner = actor.getOfficeId() != null
                && actor.getOfficeId().equals(file.getOriginatingOfficeId());
        if (!isOwner && !accessControl.isAdmin(actor)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "Only the originating office or an administrator can restore this file");
        }

        file.setDeletedAt(null);
        file.setDeletedById(null);
        file.setDeletedByName(null);
        fileRepository.save(file);

        List<CaseEntity> cases = caseRepository.findByFileId(id);
        for (CaseEntity c : cases) {
            c.setDeletedAt(null);
            c.setDeletedById(null);
            c.setDeletedByName(null);
            caseRepository.save(c);
        }

        auditLogService.log("FILE_RESTORED", userId, userName, "Restored file '" + file.getTitle() + "' from recycle bin.");
    }

    /** Hard-delete is admin-only. Irreversible — guard tightly. */
    public void permanentlyDeleteFile(String id, String userId, String userName) {
        accessControl.requireAdmin();

        FileEntity file = fileRepository.findById(id).orElse(null);
        if (file != null) {
            String title = file.getTitle();
            List<CaseEntity> cases = caseRepository.findByFileId(id);
            caseRepository.deleteAll(cases);
            fileRepository.deleteById(id);
            auditLogService.log("FILE_PERMANENTLY_DELETED", userId, userName, "Permanently deleted file '" + title + "' and its cases.");
        }
    }
}
