package com.moedtfs.backend.repository;

import com.moedtfs.backend.entity.FileAccessRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FileAccessRequestRepository extends JpaRepository<FileAccessRequest, String> {
    List<FileAccessRequest> findByUserId(String userId);
    List<FileAccessRequest> findByFileId(String fileId);
}
