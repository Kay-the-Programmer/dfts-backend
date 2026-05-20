package com.moedtfs.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MovementDto {
    private String id;
    private String fromOfficeId;
    private String toOfficeId;
    private LocalDateTime timestamp;
    private String action;
    private String notes;
    private String performedByUserId;
    private String performedByUserName;
}
