package com.moedtfs.backend.dto;

import com.moedtfs.backend.entity.CaseEntity.CaseStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreateCaseDto {
    private String fileId;
    private String title;
    private String details;
    private String originatingOfficeId;
    private String destinationOfficeId;
    private CaseStatus status;
    private List<AttachmentDto> attachments;
}
