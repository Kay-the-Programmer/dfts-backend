package com.moedtfs.backend.service;

import com.moedtfs.backend.entity.FileAccessRequest;
import com.moedtfs.backend.entity.FileEntity;
import com.moedtfs.backend.repository.FileAccessRequestRepository;
import com.moedtfs.backend.repository.FileRepository;
import com.moedtfs.backend.repository.UserRepository;
import com.moedtfs.backend.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FileAccessRequestService {

    private final FileAccessRequestRepository repository;
    private final FileRepository fileRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final AccessControlService accessControl;
    private final NotificationService notificationService;

    /**
     * List requests — admins see everything; everyone else sees only their own.
     * Mirrors the frontend's `MyAccessRequestsPage` vs admin `AccessRequestPanel` split.
     */
    public List<FileAccessRequest> getAllRequests() {
        SecurityUser user = accessControl.getCurrentUser();
        if (accessControl.isAdmin(user)) {
            return repository.findAll();
        }
        return repository.findByUserId(user.getId());
    }

    /**
     * Create a new pending request from the *authenticated* user. The client cannot
     * forge userId / userName — those come from the security context and the user
     * record on the server. The fileId/reason come from the request body.
     *
     * Defenses:
     *  - Reject if the file doesn't exist.
     *  - Reject if the user already has access (own dept or active approved request).
     *  - Reject if there is already a PENDING request from this user for this file.
     */
    public FileAccessRequest createRequest(FileAccessRequest body) {
        SecurityUser user = accessControl.getCurrentUser();

        if (body == null || body.getFileId() == null || body.getFileId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fileId is required");
        }

        FileEntity file = fileRepository.findById(body.getFileId()).orElse(null);
        if (file == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
        }

        // If the caller already has access, there's nothing to request.
        if (accessControl.canAccessFile(user, file)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have access to this file");
        }

        // Don't allow stacking pending requests for the same file.
        Optional<FileAccessRequest> existingPending = repository.findByUserId(user.getId()).stream()
                .filter(r -> file.getId().equals(r.getFileId()) && r.getStatus() == FileAccessRequest.Status.PENDING)
                .findFirst();
        if (existingPending.isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have a pending request for this file");
        }

        // Resolve display name from the persisted user (never trust client-supplied name).
        String userName = userRepository.findById(user.getId())
                .map(u -> u.getName())
                .orElse(user.getUsername());

        FileAccessRequest req = new FileAccessRequest();
        req.setFileId(file.getId());
        req.setFileName(file.getTitle());
        req.setUserId(user.getId());
        req.setUserName(userName);
        req.setReason(body.getReason() != null ? body.getReason().trim() : "");
        req.setStatus(FileAccessRequest.Status.PENDING);
        req.setRequestTimestamp(LocalDateTime.now());

        FileAccessRequest saved = repository.save(req);
        auditLogService.log("ACCESS_REQUEST_CREATED", user.getId(), userName,
                "Requested access to file '" + file.getTitle() + "' (" + file.getId() + ")");
        return saved;
    }

    /**
     * Approve / reject / revoke a request. Admin-only.
     *
     * @param expiresInDays  null  → permanent access (no expiry)
     *                        n>0   → expires `n` days from now
     *                        ignored for REJECTED / PENDING / REVOKED
     */
    public FileAccessRequest reviewRequest(String id, FileAccessRequest.Status status, Integer expiresInDays) {
        accessControl.requireAdmin();
        SecurityUser admin = accessControl.getCurrentUser();

        FileAccessRequest request = repository.findById(id).orElse(null);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found");
        }
        if (status == null || status == FileAccessRequest.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid review status");
        }

        String reviewerName = userRepository.findById(admin.getId())
                .map(u -> u.getName())
                .orElse(admin.getUsername());

        request.setStatus(status);
        request.setReviewedBy(admin.getId());
        request.setReviewedByName(reviewerName);
        request.setReviewedTimestamp(LocalDateTime.now());

        String notificationMessage = null;
        if (status == FileAccessRequest.Status.APPROVED) {
            // Honour the admin's chosen duration. Null = permanent.
            if (expiresInDays != null && expiresInDays > 0) {
                request.setExpiresAt(LocalDateTime.now().plusDays(expiresInDays));
            } else {
                request.setExpiresAt(null);
            }
            request.setRevokedAt(null);
            auditLogService.log("ACCESS_REQUEST_APPROVED", admin.getId(), reviewerName,
                    "Approved access for '" + request.getUserName() + "' to file '" + request.getFileName()
                            + "' (" + (expiresInDays == null ? "permanent" : expiresInDays + " days") + ")");
            notificationMessage = "Your access request for \"" + request.getFileName() + "\" was approved"
                    + (expiresInDays == null ? "." : " (valid for " + expiresInDays + " days).");
        } else if (status == FileAccessRequest.Status.REJECTED) {
            request.setExpiresAt(null);
            request.setRevokedAt(null);
            auditLogService.log("ACCESS_REQUEST_REJECTED", admin.getId(), reviewerName,
                    "Rejected access request from '" + request.getUserName() + "' for file '" + request.getFileName() + "'");
            notificationMessage = "Your access request for \"" + request.getFileName() + "\" was rejected.";
        } else if (status == FileAccessRequest.Status.REVOKED) {
            request.setRevokedAt(LocalDateTime.now());
            auditLogService.log("ACCESS_REQUEST_REVOKED", admin.getId(), reviewerName,
                    "Revoked access for '" + request.getUserName() + "' to file '" + request.getFileName() + "'");
            notificationMessage = "Your access to \"" + request.getFileName() + "\" was revoked.";
        }

        FileAccessRequest saved = repository.save(request);

        // Notify the requester. The "caseId" slot on the notification doubles as a generic
        // entity-id reference; we pass the fileId so the frontend's click handler (which
        // already treats 'F'-prefixed IDs as files) can navigate the user straight there.
        if (notificationMessage != null && saved.getUserId() != null) {
            notificationService.createNotification(saved.getUserId(), saved.getFileId(), notificationMessage);
        }

        return saved;
    }
}
