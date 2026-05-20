package com.moedtfs.backend.repository;

import com.moedtfs.backend.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    List<Notification> findByUserIdOrderByTimestampDesc(String userId);
}
