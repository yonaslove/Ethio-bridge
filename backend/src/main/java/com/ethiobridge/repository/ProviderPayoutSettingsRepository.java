package com.ethiobridge.repository;

import com.ethiobridge.entity.ProviderPayoutSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProviderPayoutSettingsRepository extends JpaRepository<ProviderPayoutSettings, UUID> {
}
