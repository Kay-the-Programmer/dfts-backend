package com.moedtfs.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AttachmentDto {
    private String id;
    private String name;
    private long size;
    private String type;
    private String mimeType;
    private String content; // base64
}
