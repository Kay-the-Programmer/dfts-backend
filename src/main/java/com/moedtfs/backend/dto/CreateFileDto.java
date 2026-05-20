package com.moedtfs.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreateFileDto {
    private String id;
    private String title;
    private String subject;
    private String originatingOfficeId;
    private LocalDateTime beginDate;
    private LocalDateTime endDate;
    private List<String> tags;
}
