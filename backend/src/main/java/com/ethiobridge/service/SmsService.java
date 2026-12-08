package com.ethiobridge.service;

import com.ethiobridge.entity.SmsOtpChallenge;
import com.ethiobridge.repository.SmsOtpChallengeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Telecom & Mobile Money SMS Messaging Rail for Ethiopia
 * Supports Ethio Telecom and Safaricom Ethiopia cellular networks.
 * Persists OTP challenges in PostgreSQL when repository is available, with in-memory fallback for isolated unit tests.
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    @Value("${app.sms.enabled:true}")
    private boolean smsEnabled = true;

    @Value("${app.sms.gateway-url:}")
    private String gatewayUrl;

    @Value("${app.sms.api-key:}")
    private String apiKey;

    private SmsOtpChallengeRepository otpRepository;

    @Autowired(required = false)
    public void setOtpRepository(SmsOtpChallengeRepository otpRepository) {
        this.otpRepository = otpRepository;
    }

    public record OtpEntry(String code, long expiresAtMillis, int attempts) {
        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }

    public record OtpSendResult(String code, String maskedPhone, boolean liveGatewayDispatched) {}

    private static final long OTP_TTL_MILLIS = 5 * 60 * 1000L; // 5 minutes
    private static final int MAX_OTP_ATTEMPTS = 3;
    private static final Map<String, OtpEntry> ACTIVE_OTPS = new ConcurrentHashMap<>();

    public String normalizeEthiopianPhone(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return null;
        }
        String clean = rawPhone.replaceAll("[^0-9+]", "");
        if (clean.startsWith("+251")) {
            return clean;
        }
        if (clean.startsWith("0")) {
            return "+251" + clean.substring(1);
        }
        if (clean.startsWith("251")) {
            return "+" + clean;
        }
        if (clean.startsWith("9") || clean.startsWith("7")) {
            return "+251" + clean;
        }
        return clean;
    }

    public boolean isValidEthiopianPhone(String phone) {
        String normalized = normalizeEthiopianPhone(phone);
        if (normalized == null) return false;
        return normalized.matches("^\\+251[79]\\d{8}$");
    }

    public OtpSendResult sendVerificationOtp(String rawPhone) {
        return sendOtp(rawPhone, "VERIFY");
    }

    public OtpSendResult sendOtp(String rawPhone, String purpose) {
        String phone = normalizeEthiopianPhone(rawPhone);
        if (!isValidEthiopianPhone(phone)) {
            throw new IllegalArgumentException("Invalid Ethiopian phone number. Must start with 09 (Ethio Telecom) or 07 (Safaricom).");
        }

        String normalizedPurpose = (purpose != null && !purpose.isBlank()) ? purpose.trim().toUpperCase() : "VERIFY";
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));

        if (otpRepository != null) {
            otpRepository.save(new SmsOtpChallenge(
                    phone,
                    code,
                    normalizedPurpose,
                    OffsetDateTime.now().plusSeconds(OTP_TTL_MILLIS / 1000L)
            ));
        } else {
            if (ACTIVE_OTPS.size() > 5000) {
                ACTIVE_OTPS.entrySet().removeIf(e -> e.getValue().isExpired());
            }
            ACTIVE_OTPS.put(cacheKey(phone, normalizedPurpose), new OtpEntry(code, System.currentTimeMillis() + OTP_TTL_MILLIS, 0));
        }

        String message = "LOGIN".equals(normalizedPurpose)
                ? "EthioBridge: Your sign-in verification code is " + code + ". Valid for 5 minutes. Never share this code."
                : "EthioBridge: Your security verification code is " + code + ". Valid for 5 minutes. Do not share this code.";
        boolean liveDispatched = dispatchSms(phone, message);

        return new OtpSendResult(code, maskPhone(phone), liveDispatched);
    }

    public boolean verifyOtp(String rawPhone, String code) {
        return verifyOtp(rawPhone, code, "VERIFY");
    }

    public boolean verifyOtp(String rawPhone, String code, String purpose) {
        String phone = normalizeEthiopianPhone(rawPhone);
        if (phone == null || code == null) return false;
        String normalizedPurpose = (purpose != null && !purpose.isBlank()) ? purpose.trim().toUpperCase() : "VERIFY";
        String trimmedCode = code.trim();

        if (otpRepository != null) {
            Optional<SmsOtpChallenge> opt = otpRepository.findTopByPhoneNumberAndPurposeAndConsumedFalseOrderByCreatedAtDesc(phone, normalizedPurpose);
            if (opt.isEmpty() && "VERIFY".equals(normalizedPurpose)) {
                opt = otpRepository.findTopByPhoneNumberAndConsumedFalseOrderByCreatedAtDesc(phone);
            }
            if (opt.isEmpty()) {
                return false;
            }
            SmsOtpChallenge challenge = opt.get();
            if (OffsetDateTime.now().isAfter(challenge.getExpiresAt()) || challenge.getAttempts() >= MAX_OTP_ATTEMPTS) {
                challenge.setConsumed(true);
                otpRepository.save(challenge);
                return false;
            }
            if (challenge.getCode().equals(trimmedCode)) {
                challenge.setConsumed(true);
                otpRepository.save(challenge);
                return true;
            }
            challenge.setAttempts(challenge.getAttempts() + 1);
            if (challenge.getAttempts() >= MAX_OTP_ATTEMPTS) {
                challenge.setConsumed(true);
            }
            otpRepository.save(challenge);
            return false;
        }

        String key = cacheKey(phone, normalizedPurpose);
        OtpEntry entry = ACTIVE_OTPS.get(key);
        if (entry == null && "VERIFY".equals(normalizedPurpose)) {
            entry = ACTIVE_OTPS.get(phone);
        }
        if (entry == null) {
            return false;
        }
        if (entry.isExpired() || entry.attempts() >= MAX_OTP_ATTEMPTS) {
            ACTIVE_OTPS.remove(key);
            return false;
        }
        if (entry.code().equals(trimmedCode)) {
            ACTIVE_OTPS.remove(key);
            return true;
        }
        ACTIVE_OTPS.put(key, new OtpEntry(entry.code(), entry.expiresAtMillis(), entry.attempts() + 1));
        return false;
    }

    private String cacheKey(String phone, String purpose) {
        return phone + "::" + purpose;
    }

    public void sendMilestoneFundedSms(String phone, String milestoneTitle, BigDecimal amount) {
        String cleanPhone = normalizeEthiopianPhone(phone);
        if (isValidEthiopianPhone(cleanPhone)) {
            String msg = "EthioBridge Escrow: Milestone '" + milestoneTitle + "' funded with " + amount + " ETB. Funds secured in platform escrow.";
            dispatchSms(cleanPhone, msg);
        }
    }

    public void sendPayoutDisbursedSms(String phone, String milestoneTitle, BigDecimal netAmount, String rail) {
        String cleanPhone = normalizeEthiopianPhone(phone);
        if (isValidEthiopianPhone(cleanPhone)) {
            String msg = "EthioBridge Payout: " + netAmount + " ETB for '" + milestoneTitle + "' transferred via " + rail + ".";
            dispatchSms(cleanPhone, msg);
        }
    }

    public void sendDisputeAlertSms(String phone, String contractTitle, String reason) {
        String cleanPhone = normalizeEthiopianPhone(phone);
        if (isValidEthiopianPhone(cleanPhone)) {
            String msg = "EthioBridge Alert: Dispute raised on '" + contractTitle + "'. Reason: " + reason + ". Arbitration team reviewing.";
            dispatchSms(cleanPhone, msg);
        }
    }

    private boolean dispatchSms(String recipientPhone, String message) {
        if (!smsEnabled) {
            return false;
        }

        if (gatewayUrl != null && !gatewayUrl.isBlank() && apiKey != null && !apiKey.isBlank()) {
            try {
                java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder()
                        .connectTimeout(java.time.Duration.ofSeconds(5))
                        .build();

                String json = "{\"to\":\"" + recipientPhone + "\",\"message\":\"" + message.replace("\"", "\\\"") + "\"}";
                java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(gatewayUrl))
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json")
                        .timeout(java.time.Duration.ofSeconds(10))
                        .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                        .build();

                java.net.http.HttpResponse<String> res = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() >= 200 && res.statusCode() < 300) {
                    log.info("[SMS DISPATCHED via Live Gateway] To: {}", maskPhone(recipientPhone));
                    return true;
                }
                log.warn("SMS gateway responded with status {}: {}", res.statusCode(), res.body());
            } catch (Exception ex) {
                log.warn("Failed to dispatch via live SMS gateway, falling back to transaction log: {}", ex.getMessage());
            }
        }

        log.info("[ETHIO TELECOM / TELEBIRR SMS RAIL] Destination: {} | Message: \"{}\"",
                maskPhone(recipientPhone), message);
        return false;
    }

    private String maskPhone(String phone) {
        if (phone != null && phone.length() >= 10) {
            return phone.substring(0, 7) + "***" + phone.substring(phone.length() - 2);
        }
        return phone;
    }
}
