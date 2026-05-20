package com.moedtfs.backend.mapper;

import com.moedtfs.backend.dto.AttachmentDto;
import com.moedtfs.backend.dto.CaseDto;
import com.moedtfs.backend.dto.CommentDto;
import com.moedtfs.backend.dto.MovementDto;
import com.moedtfs.backend.entity.Attachment;
import com.moedtfs.backend.entity.CaseEntity;
import com.moedtfs.backend.entity.Comment;
import com.moedtfs.backend.entity.Movement;

import java.util.stream.Collectors;

public class CaseMapper {

    public static CaseDto toDto(CaseEntity caseEntity) {
        if (caseEntity == null) return null;

        return CaseDto.builder()
                .id(caseEntity.getId())
                .fileId(caseEntity.getFileId())
                .caseNumber(caseEntity.getCaseNumber())
                .title(caseEntity.getTitle())
                .details(caseEntity.getDetails())
                .originatingOfficeId(caseEntity.getOriginatingOfficeId())
                .currentOfficeId(caseEntity.getCurrentOfficeId())
                .destinationOfficeId(caseEntity.getDestinationOfficeId())
                .status(caseEntity.getStatus())
                .createdAt(caseEntity.getCreatedAt())
                .createdByUserId(caseEntity.getCreatedByUserId())
                .createdByUserName(caseEntity.getCreatedByUserName())
                .movementHistory(caseEntity.getMovementHistory() != null ? 
                    caseEntity.getMovementHistory().stream().map(CaseMapper::toDto).collect(Collectors.toList()) : null)
                .attachments(caseEntity.getAttachments() != null ? 
                    caseEntity.getAttachments().stream().map(CaseMapper::toDto).collect(Collectors.toList()) : null)
                .comments(caseEntity.getComments() != null ? 
                    caseEntity.getComments().stream().map(CaseMapper::toDto).collect(Collectors.toList()) : null)
                .build();
    }

    public static MovementDto toDto(Movement movement) {
        if (movement == null) return null;
        return MovementDto.builder()
                .id(movement.getId())
                .fromOfficeId(movement.getFromOfficeId())
                .toOfficeId(movement.getToOfficeId())
                .timestamp(movement.getTimestamp())
                .action(movement.getAction())
                .notes(movement.getNotes())
                .performedByUserId(movement.getPerformedByUserId())
                .performedByUserName(movement.getPerformedByUserName())
                .build();
    }

    public static AttachmentDto toDto(Attachment attachment) {
        if (attachment == null) return null;
        return AttachmentDto.builder()
                .id(attachment.getId())
                .name(attachment.getName())
                .size(attachment.getSize())
                .type(attachment.getType())
                .mimeType(attachment.getMimeType())
                .content(attachment.getContent())
                .build();
    }

    public static Attachment fromDto(AttachmentDto dto) {
        if (dto == null) return null;
        return Attachment.builder()
                .name(dto.getName())
                .size(dto.getSize())
                .type(dto.getType())
                .mimeType(dto.getMimeType())
                .content(dto.getContent())
                .build();
    }

    public static CommentDto toDto(Comment comment) {
        if (comment == null) return null;
        return CommentDto.builder()
                .id(comment.getId())
                .userId(comment.getUserId())
                .userName(comment.getUserName())
                .userInitials(comment.getUserInitials())
                .content(comment.getContent())
                .timestamp(comment.getTimestamp())
                .build();
    }
}
