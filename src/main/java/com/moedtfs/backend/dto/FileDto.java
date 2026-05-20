package com.moedtfs.backend.dto;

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
public class FileDto {
    private String id;
    private String title;
    private String subject;
    private String originatingOfficeId;
    private LocalDateTime createdAt;
    private LocalDateTime beginDate;
    private LocalDateTime endDate;
    private List<String> tags;
    private LocalDateTime deletedAt;
    private String deletedById;
    private String deletedByName;
}
