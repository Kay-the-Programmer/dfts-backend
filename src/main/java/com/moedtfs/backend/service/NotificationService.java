package com.moedtfs.backend.service;

import com.moedtfs.backend.entity.Notification;
import com.moedtfs.backend.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;

    public List<Notification> getNotificationsForUser(String userId) {
        return notificationRepository.findByUserIdOrderByTimestampDesc(userId);
    }

    public List<Notification> getAllNotifications() {
        return notificationRepository.findAll();
    }

    public Notification createNotification(String userId, String caseId, String message) {
        Notification notification = Notification.builder()
                .userId(userId)
                .caseId(caseId)
                .message(message)
                .isRead(false)
                .timestamp(LocalDateTime.now())
                .build();
        return notificationRepository.save(notification);
    }

    public Notification markRead(String id) {
        Notification notification = notificationRepository.findById(id).orElse(null);
        if (notification == null) return null;
        notification.setRead(true);
        return notificationRepository.save(notification);
    }

    public void markAllReadForUser(String userId) {
        List<Notification> notifications = notificationRepository.findByUserIdOrderByTimestampDesc(userId);
        notifications.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(notifications);
    }
}
