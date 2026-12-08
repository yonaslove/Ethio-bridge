package com.ethiobridge.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "sms_otp_challenges")
public class SmsOtpChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "phone_number", nullable = false, length = 32)
    private String phoneNumber;

    @Column(name = "code", nullable = false, length = 16)
    private String code;

    @Column(name = "purpose", nullable = false, length = 32)
    private String purpose = "VERIFY";

    @Column(name = "attempts", nullable = false)
    private int attempts = 0;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "consumed", nullable = false)
    private boolean consumed = false;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public SmsOtpChallenge() {}

    public SmsOtpChallenge(String phoneNumber, String code, String purpose, OffsetDateTime expiresAt) {
        this.phoneNumber = phoneNumber;
        this.code = code;
        this.purpose = purpose != null ? purpose : "VERIFY";
        this.expiresAt = expiresAt;
        this.createdAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getCode() { return code; }
    public String getPurpose() { return purpose; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public boolean isConsumed() { return consumed; }
    public void setConsumed(boolean consumed) { this.consumed = consumed; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
