package com.ethiobridge.service;

import com.ethiobridge.config.RealtimeWebSocketHandler;
import com.ethiobridge.entity.Notification;
import com.ethiobridge.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private RealtimeWebSocketHandler realtimeWebSocketHandler;
    private FcmPushService fcmPushService;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Autowired(required = false)
    public void setRealtimeHooks(RealtimeWebSocketHandler realtimeWebSocketHandler, FcmPushService fcmPushService) {
        this.realtimeWebSocketHandler = realtimeWebSocketHandler;
        this.fcmPushService = fcmPushService;
    }

    public Notification sendNotification(UUID userId, String title, String message, String type, String linkUrl) {
        Notification notification = new Notification(userId, title, message, type, linkUrl);
        Notification saved = notificationRepository.save(notification);

        if (realtimeWebSocketHandler != null) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("id", saved.getId());
            payload.put("title", saved.getTitle());
            payload.put("message", saved.getMessage());
            payload.put("type", saved.getType());
            payload.put("linkUrl", saved.getLinkUrl());
            payload.put("isRead", saved.isRead());
            payload.put("createdAt", saved.getCreatedAt());
            realtimeWebSocketHandler.sendToUser(userId, "NOTIFICATION", payload);
        }

        if (fcmPushService != null) {
            Map<String, String> data = new HashMap<>();
            data.put("notificationId", saved.getId().toString());
            data.put("type", type != null ? type : "GENERAL");
            if (linkUrl != null) data.put("linkUrl", linkUrl);
            fcmPushService.sendPushToUser(userId, title, message, data);
        }

        return saved;
    }

    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(UUID userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    public void markAsRead(UUID notificationId, UUID userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    public void deleteNotification(UUID notificationId, UUID userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                notificationRepository.delete(n);
            }
        });
    }

    public void markAllAsRead(UUID userId) {
        List<Notification> unread = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : unread) {
            if (!n.isRead()) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        }
    }
}
