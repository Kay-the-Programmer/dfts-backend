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
public class CommentDto {
    private String id;
    private String userId;
    private String userName;
    private String userInitials;
    private String content;
    private LocalDateTime timestamp;
}
