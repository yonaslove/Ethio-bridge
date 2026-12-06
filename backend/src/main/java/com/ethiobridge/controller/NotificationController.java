package com.ethiobridge.controller;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.DeviceToken;
import com.ethiobridge.entity.Notification;
import com.ethiobridge.service.FcmPushService;
import com.ethiobridge.service.NotificationService;
import com.ethiobridge.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;
    private FcmPushService fcmPushService;

    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    @Autowired(required = false)
    public void setFcmPushService(FcmPushService fcmPushService) {
        this.fcmPushService = fcmPushService;
    }

    @GetMapping
    public ResponseEntity<List<Notification>> getMyNotifications(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(notificationService.getUserNotifications(user.getId()));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        long count = notificationService.getUnreadCount(user.getId());
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable UUID id, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        notificationService.markAsRead(id, user.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotification(@PathVariable UUID id, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        notificationService.deleteNotification(id, user.getId());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/mark-all-read")
    public ResponseEntity<Void> markAllAsRead(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        notificationService.markAllAsRead(user.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/register-device")
    public ResponseEntity<Map<String, Object>> registerDevice(@RequestBody Map<String, String> body, Authentication auth) {
        if (fcmPushService == null) {
            return ResponseEntity.ok(Map.of("registered", false, "message", "Push service disabled"));
        }
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String token = body.get("token");
        String platform = body.getOrDefault("platform", "WEB");
        String deviceName = body.get("deviceName");
        DeviceToken saved = fcmPushService.registerDevice(user.getId(), token, platform, deviceName);
        return ResponseEntity.ok(Map.of(
                "registered", true,
                "id", saved.getId(),
                "platform", saved.getPlatform(),
                "deviceName", saved.getDeviceName() != null ? saved.getDeviceName() : ""
        ));
    }

    @DeleteMapping("/unregister-device")
    public ResponseEntity<Void> unregisterDevice(@RequestParam String token, Authentication auth) {
        if (fcmPushService != null) {
            AppUser user = userService.getOrCreateCurrentUser(auth);
            fcmPushService.unregisterDevice(user.getId(), token);
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/devices")
    public ResponseEntity<List<DeviceToken>> getMyDevices(Authentication auth) {
        if (fcmPushService == null) {
            return ResponseEntity.ok(List.of());
        }
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(fcmPushService.getUserDevices(user.getId()));
    }
}
