package com.ethiobridge.service;

import com.ethiobridge.entity.DeviceToken;
import com.ethiobridge.repository.DeviceTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class FcmPushService {

    private static final Logger log = LoggerFactory.getLogger(FcmPushService.class);

    private final DeviceTokenRepository deviceTokenRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.fcm.server-key:}")
    private String fcmServerKey;

    public FcmPushService(DeviceTokenRepository deviceTokenRepository) {
        this.deviceTokenRepository = deviceTokenRepository;
    }

    public DeviceToken registerDevice(UUID userId, String token, String platform, String deviceName) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Device push token is required");
        }
        String cleanToken = token.trim();
        String cleanPlatform = platform != null && !platform.isBlank() ? platform.trim().toUpperCase() : "WEB";
        String cleanName = deviceName != null && !deviceName.isBlank() ? deviceName.trim() : cleanPlatform + " Device";

        Optional<DeviceToken> existing = deviceTokenRepository.findByToken(cleanToken);
        if (existing.isPresent()) {
            DeviceToken dt = existing.get();
            dt.setUserId(userId);
            dt.setPlatform(cleanPlatform);
            dt.setDeviceName(cleanName);
            dt.setUpdatedAt(OffsetDateTime.now());
            return deviceTokenRepository.save(dt);
        }

        return deviceTokenRepository.save(new DeviceToken(userId, cleanToken, cleanPlatform, cleanName));
    }

    public void unregisterDevice(UUID userId, String token) {
        if (token != null && !token.isBlank()) {
            deviceTokenRepository.deleteByUserIdAndToken(userId, token.trim());
        }
    }

    @Transactional(readOnly = true)
    public List<DeviceToken> getUserDevices(UUID userId) {
        return deviceTokenRepository.findByUserId(userId);
    }

    public void sendPushToUser(UUID userId, String title, String body, Map<String, String> data) {
        if (fcmServerKey == null || fcmServerKey.isBlank()) {
            return;
        }
        List<DeviceToken> tokens = deviceTokenRepository.findByUserId(userId);
        if (tokens.isEmpty()) {
            return;
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "key=" + fcmServerKey);

        for (DeviceToken dt : tokens) {
            try {
                Map<String, Object> payload = Map.of(
                        "to", dt.getToken(),
                        "notification", Map.of(
                                "title", title != null ? title : "EthioBridge",
                                "body", body != null ? body : "",
                                "sound", "default"
                        ),
                        "data", data != null ? data : Map.of(),
                        "priority", "high"
                );
                restTemplate.postForEntity("https://fcm.googleapis.com/fcm/send", new HttpEntity<>(payload, headers), String.class);
            } catch (Exception ex) {
                log.debug("FCM dispatch skipped/failed for token {}: {}", dt.getId(), ex.getMessage());
            }
        }
    }
}
