package com.moedtfs.backend.controller;

import com.moedtfs.backend.entity.FileAccessRequest;
import com.moedtfs.backend.service.FileAccessRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/access-requests")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FileAccessRequestController {
    private final FileAccessRequestService service;

    @GetMapping
    public ResponseEntity<List<FileAccessRequest>> getAllRequests() {
        // Service scopes the result: admin → all, otherwise → caller's own requests.
        return ResponseEntity.ok(service.getAllRequests());
    }

    @PostMapping
    public ResponseEntity<FileAccessRequest> createRequest(@RequestBody FileAccessRequest request) {
        // Service uses the authenticated user; the client cannot forge userId/userName.
        return ResponseEntity.ok(service.createRequest(request));
    }

    /**
     * Approve / reject / revoke a request.
     *
     * reviewerId / reviewerName are intentionally NOT accepted from the client — they
     * come from the authenticated session inside the service. `expiresInDays` is the
     * admin's chosen duration for an APPROVED status (null = permanent, ignored otherwise).
     */
    @PostMapping("/{id}/review")
    public ResponseEntity<FileAccessRequest> reviewRequest(
            @PathVariable String id,
            @RequestParam FileAccessRequest.Status status,
            @RequestParam(required = false) Integer expiresInDays) {
        return ResponseEntity.ok(service.reviewRequest(id, status, expiresInDays));
    }
}
