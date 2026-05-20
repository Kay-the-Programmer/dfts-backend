package com.moedtfs.backend.mapper;

import com.moedtfs.backend.dto.FileDto;
import com.moedtfs.backend.entity.FileEntity;

public class FileMapper {

    public static FileDto toDto(FileEntity fileEntity) {
        if (fileEntity == null) return null;

        return FileDto.builder()
                .id(fileEntity.getId())
                .title(fileEntity.getTitle())
                .subject(fileEntity.getSubject())
                .originatingOfficeId(fileEntity.getOriginatingOfficeId())
                .createdAt(fileEntity.getCreatedAt())
                .beginDate(fileEntity.getBeginDate())
                .endDate(fileEntity.getEndDate())
                .tags(fileEntity.getTags())
                .deletedAt(fileEntity.getDeletedAt())
                .deletedById(fileEntity.getDeletedById())
                .deletedByName(fileEntity.getDeletedByName())
                .build();
    }
}
