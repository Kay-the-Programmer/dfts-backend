package com.moedtfs.backend.controller;

import com.moedtfs.backend.dto.CaseDto;
import com.moedtfs.backend.dto.CreateCaseDto;
import com.moedtfs.backend.entity.Attachment;
import com.moedtfs.backend.entity.CaseEntity;
import com.moedtfs.backend.mapper.CaseMapper;
import com.moedtfs.backend.service.CaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/cases")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CaseController {
    private final CaseService caseService;

    @GetMapping
    public ResponseEntity<List<CaseDto>> getAllCases() {
        return ResponseEntity.ok(caseService.getAllCases().stream().map(CaseMapper::toDto).collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CaseDto> getCaseById(@PathVariable String id) {
        return ResponseEntity.ok(CaseMapper.toDto(caseService.getCaseById(id)));
    }

    @GetMapping("/office/{officeId}")
    public ResponseEntity<List<CaseDto>> getCasesInOffice(@PathVariable String officeId) {
        return ResponseEntity.ok(caseService.getCasesInOffice(officeId).stream().map(CaseMapper::toDto).collect(Collectors.toList()));
    }

    @PostMapping
    public ResponseEntity<CaseDto> createCase(@RequestBody CreateCaseDto dto, @RequestParam String userId, @RequestParam String userName) {
        CaseEntity caseEntity = new CaseEntity();
        caseEntity.setTitle(dto.getTitle());
        caseEntity.setDetails(dto.getDetails());
        caseEntity.setFileId(dto.getFileId());
        caseEntity.setOriginatingOfficeId(dto.getOriginatingOfficeId());
        caseEntity.setCurrentOfficeId(dto.getOriginatingOfficeId());
        caseEntity.setDestinationOfficeId(dto.getDestinationOfficeId());
        caseEntity.setStatus(dto.getStatus() != null ? dto.getStatus() : CaseEntity.CaseStatus.DRAFT);

        if (dto.getAttachments() != null) {
            List<Attachment> attachments = dto.getAttachments().stream()
                    .map(CaseMapper::fromDto)
                    .collect(Collectors.toList());
            caseEntity.setAttachments(attachments);
        } else {
            caseEntity.setAttachments(new ArrayList<>());
        }

        return ResponseEntity.ok(CaseMapper.toDto(caseService.saveCase(caseEntity, userId, userName)));
    }

    @PostMapping("/{id}/send")
    public ResponseEntity<CaseDto> sendCase(
            @PathVariable String id,
            @RequestParam String destinationOfficeId,
            @RequestParam String userId,
            @RequestParam String userName) {
        return ResponseEntity.ok(CaseMapper.toDto(caseService.sendCase(id, destinationOfficeId, userId, userName)));
    }

    @PostMapping("/{id}/receive")
    public ResponseEntity<CaseDto> receiveCase(
            @PathVariable String id,
            @RequestParam(required = false) String notes,
            @RequestParam String userId,
            @RequestParam String userName) {
        return ResponseEntity.ok(CaseMapper.toDto(caseService.receiveCase(id, notes, userId, userName)));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<CaseDto> approveCase(
            @PathVariable String id,
            @RequestParam(required = false) String notes,
            @RequestParam String userId,
            @RequestParam String userName) {
        return ResponseEntity.ok(CaseMapper.toDto(caseService.approveCase(id, notes, userId, userName)));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<CaseDto> rejectCase(
            @PathVariable String id,
            @RequestParam(required = false) String notes,
            @RequestParam String userId,
            @RequestParam String userName) {
        return ResponseEntity.ok(CaseMapper.toDto(caseService.rejectCase(id, notes, userId, userName)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<CaseDto> completeCase(
            @PathVariable String id,
            @RequestParam(required = false) String notes,
            @RequestParam String userId,
            @RequestParam String userName) {
        return ResponseEntity.ok(CaseMapper.toDto(caseService.completeCase(id, notes, userId, userName)));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<CaseDto> addComment(
            @PathVariable String id,
            @RequestParam String userId,
            @RequestParam String userName,
            @RequestParam String content) {
        return ResponseEntity.ok(CaseMapper.toDto(caseService.addComment(id, userId, userName, content)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CaseDto> updateCase(
            @PathVariable String id,
            @RequestBody CreateCaseDto dto,
            @RequestParam String userId,
            @RequestParam String userName) {
        CaseEntity caseEntity = new CaseEntity();
        caseEntity.setTitle(dto.getTitle());
        caseEntity.setDetails(dto.getDetails());
        caseEntity.setStatus(dto.getStatus());
        caseEntity.setDestinationOfficeId(dto.getDestinationOfficeId());

        if (dto.getAttachments() != null) {
            List<Attachment> attachments = dto.getAttachments().stream()
                    .map(CaseMapper::fromDto)
                    .collect(Collectors.toList());
            caseEntity.setAttachments(attachments);
        }

        return ResponseEntity.ok(CaseMapper.toDto(caseService.updateCase(id, caseEntity, userId, userName)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCase(
            @PathVariable String id,
            @RequestParam String userId,
            @RequestParam String userName) {
        caseService.deleteCase(id, userId, userName);
        return ResponseEntity.ok().build();
    }
}
