package com.moedtfs.backend.controller;

import com.moedtfs.backend.dto.CreateFileDto;
import com.moedtfs.backend.dto.FileDto;
import com.moedtfs.backend.entity.FileEntity;
import com.moedtfs.backend.mapper.FileMapper;
import com.moedtfs.backend.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FileController {
    private final FileService fileService;

    @GetMapping
    public ResponseEntity<List<FileDto>> getAllFiles() {
        return ResponseEntity.ok(fileService.getAllFiles().stream().map(FileMapper::toDto).collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileDto> getFileById(@PathVariable String id) {
        return ResponseEntity.ok(FileMapper.toDto(fileService.getFileById(id)));
    }

    @PostMapping
    public ResponseEntity<FileDto> createFile(@RequestBody CreateFileDto dto, @RequestParam String userId, @RequestParam String userName) {
        FileEntity file = new FileEntity();
        if (dto.getId() != null && !dto.getId().isEmpty()) {
            file.setId(dto.getId());
        }
        file.setTitle(dto.getTitle());
        file.setSubject(dto.getSubject());
        file.setOriginatingOfficeId(dto.getOriginatingOfficeId());
        file.setBeginDate(dto.getBeginDate());
        file.setEndDate(dto.getEndDate());
        file.setTags(dto.getTags());
        file.setCreatedAt(java.time.LocalDateTime.now());
        return ResponseEntity.ok(FileMapper.toDto(fileService.saveFile(file, userId, userName)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFile(
            @PathVariable String id, 
            @RequestHeader("X-User-Id") String userId, 
            @RequestHeader("X-User-Name") String userName) {
        fileService.deleteFile(id, userId, userName);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/restore")
    public ResponseEntity<Void> restoreFile(@PathVariable String id, @RequestParam String userId, @RequestParam String userName) {
        fileService.restoreFile(id, userId, userName);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/permanent")
    public ResponseEntity<Void> permanentlyDeleteFile(
            @PathVariable String id,
            @RequestParam String userId,
            @RequestParam String userName) {
        fileService.permanentlyDeleteFile(id, userId, userName);
        return ResponseEntity.ok().build();
    }
}
