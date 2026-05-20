package com.moedtfs.backend.dto;

import com.moedtfs.backend.entity.CaseEntity.CaseStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CaseDto {
    private String id;
    private String fileId;
    private String caseNumber;
    private String title;
    private String details;
    private String originatingOfficeId;
    private String currentOfficeId;
    private String destinationOfficeId;
    private CaseStatus status;
    private LocalDateTime createdAt;
    private String createdByUserId;
    private String createdByUserName;
    
    private List<MovementDto> movementHistory;
    private List<AttachmentDto> attachments;
    private List<CommentDto> comments;
}
