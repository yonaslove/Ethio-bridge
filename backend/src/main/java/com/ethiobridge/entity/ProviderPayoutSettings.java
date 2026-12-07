package com.ethiobridge.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "provider_payout_settings")
public class ProviderPayoutSettings {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "payout_method", nullable = false, length = 40)
    private String payoutMethod = "TELEBIRR";

    @Column(name = "payout_account", nullable = false, length = 120)
    private String payoutAccount;

    @Column(name = "payout_account_name", nullable = false, length = 120)
    private String payoutAccountName;

    @Column(name = "bank_name", length = 120)
    private String bankName;

    @Column(name = "verified", nullable = false)
    private boolean verified = false;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    public ProviderPayoutSettings() {}

    public ProviderPayoutSettings(UUID userId, String payoutMethod, String payoutAccount, String payoutAccountName, String bankName) {
        this.userId = userId;
        this.payoutMethod = payoutMethod;
        this.payoutAccount = payoutAccount;
        this.payoutAccountName = payoutAccountName;
        this.bankName = bankName;
        this.updatedAt = OffsetDateTime.now();
    }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getPayoutMethod() { return payoutMethod; }
    public void setPayoutMethod(String payoutMethod) { this.payoutMethod = payoutMethod; }
    public String getPayoutAccount() { return payoutAccount; }
    public void setPayoutAccount(String payoutAccount) { this.payoutAccount = payoutAccount; }
    public String getPayoutAccountName() { return payoutAccountName; }
    public void setPayoutAccountName(String payoutAccountName) { this.payoutAccountName = payoutAccountName; }
    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
