package com.ethiobridge.repository;

import com.ethiobridge.entity.WalletWithdrawal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalletWithdrawalRepository extends JpaRepository<WalletWithdrawal, UUID> {
    List<WalletWithdrawal> findByProviderUserIdOrderByCreatedAtDesc(UUID providerUserId);
    Optional<WalletWithdrawal> findByTransferRef(String transferRef);
}
