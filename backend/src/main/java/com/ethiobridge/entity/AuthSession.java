package com.ethiobridge.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "auth_sessions")
public class AuthSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "access_token", nullable = false, unique = true, length = 128)
    private String accessToken;

    @Column(name = "refresh_token", nullable = false, unique = true, length = 128)
    private String refreshToken;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "username", nullable = false, length = 255)
    private String username;

    @Column(name = "roles_csv", nullable = false, length = 255)
    private String rolesCsv = "SEEKER";

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "refresh_expires_at", nullable = false)
    private OffsetDateTime refreshExpiresAt;

    @Column(name = "revoked", nullable = false)
    private boolean revoked = false;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public AuthSession() {}

    public AuthSession(String accessToken, String refreshToken, UUID userId, String username,
                       String rolesCsv, OffsetDateTime expiresAt, OffsetDateTime refreshExpiresAt) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.userId = userId;
        this.username = username;
        this.rolesCsv = rolesCsv != null && !rolesCsv.isBlank() ? rolesCsv : "SEEKER";
        this.expiresAt = expiresAt;
        this.refreshExpiresAt = refreshExpiresAt;
        this.createdAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
    public UUID getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getRolesCsv() { return rolesCsv; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(OffsetDateTime expiresAt) { this.expiresAt = expiresAt; }
    public OffsetDateTime getRefreshExpiresAt() { return refreshExpiresAt; }
    public void setRefreshExpiresAt(OffsetDateTime refreshExpiresAt) { this.refreshExpiresAt = refreshExpiresAt; }
    public boolean isRevoked() { return revoked; }
    public void setRevoked(boolean revoked) { this.revoked = revoked; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
