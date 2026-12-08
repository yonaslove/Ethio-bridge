package com.ethiobridge.repository;

import com.ethiobridge.entity.AuthSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {
    Optional<AuthSession> findByAccessTokenAndRevokedFalse(String accessToken);
    Optional<AuthSession> findByRefreshTokenAndRevokedFalse(String refreshToken);
    List<AuthSession> findByUserIdAndRevokedFalse(UUID userId);
}
