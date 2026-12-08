package com.ethiobridge.service;

import com.ethiobridge.entity.DeviceToken;
import com.ethiobridge.repository.DeviceTokenRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;

/**
 * Firebase Cloud Messaging (FCM HTTP v1 API) push service using Google OAuth2 Service Account RS256 JWT tokens.
 */
@Service
@Transactional
public class FcmPushService {

    private static final Logger log = LoggerFactory.getLogger(FcmPushService.class);
    private static final String FCM_SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
    private static final String OAUTH_TOKEN_URL = "https://oauth2.googleapis.com/token";

    private final DeviceTokenRepository deviceTokenRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.fcm.project-id:}")
    private String fcmProjectId;

    @Value("${app.fcm.service-account-json:}")
    private String serviceAccountJson;

    private volatile String cachedAccessToken;
    private volatile long tokenExpiresAtEpochSec = 0L;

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

    public boolean isFcmConfigured() {
        return serviceAccountJson != null && !serviceAccountJson.isBlank()
                && ((fcmProjectId != null && !fcmProjectId.isBlank()) || serviceAccountJson.contains("project_id"));
    }

    public Map<String, Object> buildHttpV1Message(String deviceToken, String title, String body, Map<String, String> data) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("token", deviceToken);
        message.put("notification", Map.of(
                "title", title != null ? title : "EthioBridge",
                "body", body != null ? body : ""
        ));
        if (data != null && !data.isEmpty()) {
            message.put("data", data);
        }
        message.put("android", Map.of("priority", "high"));
        message.put("webpush", Map.of(
                "headers", Map.of("Urgency", "high"),
                "notification", Map.of(
                        "title", title != null ? title : "EthioBridge",
                        "body", body != null ? body : "",
                        "icon", "/images/eb-logo.png"
                )
        ));
        return Map.of("message", message);
    }

    public void sendPushToUser(UUID userId, String title, String body, Map<String, String> data) {
        if (!isFcmConfigured()) {
            return;
        }
        List<DeviceToken> tokens = deviceTokenRepository.findByUserId(userId);
        if (tokens.isEmpty()) {
            return;
        }

        try {
            JsonNode sa = objectMapper.readTree(serviceAccountJson);
            String resolvedProjectId = (fcmProjectId != null && !fcmProjectId.isBlank())
                    ? fcmProjectId.trim()
                    : sa.path("project_id").asText("");
            if (resolvedProjectId.isBlank()) {
                return;
            }

            String accessToken = getOrRefreshAccessToken(sa);
            if (accessToken == null || accessToken.isBlank()) {
                return;
            }

            String endpoint = "https://fcm.googleapis.com/v1/projects/" + resolvedProjectId + "/messages:send";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            for (DeviceToken dt : tokens) {
                try {
                    Map<String, Object> payload = buildHttpV1Message(dt.getToken(), title, body, data);
                    restTemplate.postForEntity(endpoint, new HttpEntity<>(payload, headers), String.class);
                } catch (Exception ex) {
                    log.debug("FCM v1 dispatch failed for token {}: {}", dt.getId(), ex.getMessage());
                }
            }
        } catch (Exception ex) {
            log.debug("FCM v1 setup skipped/failed: {}", ex.getMessage());
        }
    }

    private synchronized String getOrRefreshAccessToken(JsonNode sa) throws Exception {
        long now = Instant.now().getEpochSecond();
        if (cachedAccessToken != null && now < tokenExpiresAtEpochSec - 60) {
            return cachedAccessToken;
        }

        String clientEmail = sa.path("client_email").asText("");
        String privateKeyPem = sa.path("private_key").asText("");
        if (clientEmail.isBlank() || privateKeyPem.isBlank()) {
            return null;
        }

        String cleanKey = privateKeyPem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("\\n", "")
                .replaceAll("\\s+", "");
        byte[] keyBytes = Base64.getDecoder().decode(cleanKey);
        PrivateKey privateKey = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(keyBytes));

        Base64.Encoder b64Url = Base64.getUrlEncoder().withoutPadding();
        String headerJson = "{\"alg\":\"RS256\",\"typ\":\"JWT\"}";
        String claimJson = objectMapper.writeValueAsString(Map.of(
                "iss", clientEmail,
                "scope", FCM_SCOPE,
                "aud", OAUTH_TOKEN_URL,
                "iat", now,
                "exp", now + 3600
        ));

        String signingInput = b64Url.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8))
                + "." + b64Url.encodeToString(claimJson.getBytes(StandardCharsets.UTF_8));

        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(privateKey);
        signer.update(signingInput.getBytes(StandardCharsets.UTF_8));
        String assertion = signingInput + "." + b64Url.encodeToString(signer.sign());

        HttpHeaders formHeaders = new HttpHeaders();
        formHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "urn:ietf:params:oauth:grant-type:jwt-bearer");
        form.add("assertion", assertion);

        String tokenRes = restTemplate.postForObject(OAUTH_TOKEN_URL, new HttpEntity<>(form, formHeaders), String.class);
        JsonNode tokenNode = objectMapper.readTree(tokenRes);
        cachedAccessToken = tokenNode.path("access_token").asText("");
        long expiresIn = tokenNode.path("expires_in").asLong(3600);
        tokenExpiresAtEpochSec = now + expiresIn;
        return cachedAccessToken;
    }
}
