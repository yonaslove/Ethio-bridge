package com.ethiobridge.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "wallet_withdrawals")
public class WalletWithdrawal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "provider_user_id", nullable = false)
    private UUID providerUserId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    private String currency = "ETB";

    @Column(name = "payout_method", nullable = false, length = 40)
    private String payoutMethod;

    @Column(name = "payout_account", nullable = false, length = 120)
    private String payoutAccount;

    @Column(name = "payout_account_name", nullable = false, length = 120)
    private String payoutAccountName;

    @Column(name = "bank_name", length = 120)
    private String bankName;

    @Column(name = "transfer_ref", nullable = false, unique = true, length = 100)
    private String transferRef;

    @Column(nullable = false, length = 30)
    private String status = "PENDING"; // PENDING, PROCESSING, SETTLED, FAILED

    @Column(name = "gateway_response", columnDefinition = "TEXT")
    private String gatewayResponse;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "settled_at")
    private OffsetDateTime settledAt;

    public WalletWithdrawal() {}

    public WalletWithdrawal(UUID providerUserId, BigDecimal amount, String payoutMethod, String payoutAccount,
                            String payoutAccountName, String bankName, String transferRef) {
        this.providerUserId = providerUserId;
        this.amount = amount;
        this.payoutMethod = payoutMethod;
        this.payoutAccount = payoutAccount;
        this.payoutAccountName = payoutAccountName;
        this.bankName = bankName;
        this.transferRef = transferRef;
        this.createdAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getProviderUserId() { return providerUserId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getPayoutMethod() { return payoutMethod; }
    public String getPayoutAccount() { return payoutAccount; }
    public String getPayoutAccountName() { return payoutAccountName; }
    public String getBankName() { return bankName; }
    public String getTransferRef() { return transferRef; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getGatewayResponse() { return gatewayResponse; }
    public void setGatewayResponse(String gatewayResponse) { this.gatewayResponse = gatewayResponse; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getSettledAt() { return settledAt; }
    public void setSettledAt(OffsetDateTime settledAt) { this.settledAt = settledAt; }
}
