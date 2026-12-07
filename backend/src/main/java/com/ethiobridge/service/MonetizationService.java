package com.ethiobridge.service;

import com.ethiobridge.entity.Listing;
import com.ethiobridge.entity.PlatformRevenue;
import com.ethiobridge.entity.ProviderProfile;
import com.ethiobridge.repository.ListingRepository;
import com.ethiobridge.repository.PlatformRevenueRepository;
import com.ethiobridge.repository.ProviderProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@Transactional
public class MonetizationService {

    private final PlatformRevenueRepository revenueRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final ListingRepository listingRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final PaymentService paymentService;

    public MonetizationService(PlatformRevenueRepository revenueRepository,
                               ProviderProfileRepository providerProfileRepository,
                               ListingRepository listingRepository,
                               NotificationService notificationService,
                               AuditLogService auditLogService,
                               PaymentService paymentService) {
        this.revenueRepository = revenueRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.listingRepository = listingRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.paymentService = paymentService;
    }

    public PlatformRevenue recordEscrowCommission(UUID milestoneId, UUID payerUserId, BigDecimal grossAmount,
                                                 BigDecimal feeAmount, BigDecimal netAmount, String description) {
        String ref = "REV-ESC-" + System.currentTimeMillis();
        PlatformRevenue revenue = new PlatformRevenue(
                "ESCROW_COMMISSION",
                milestoneId,
                payerUserId,
                grossAmount,
                feeAmount,
                netAmount,
                "SYSTEM_ESCROW",
                ref,
                description
        );
        PlatformRevenue saved = revenueRepository.save(revenue);
        auditLogService.log(payerUserId, "RECORD_REVENUE", "PlatformRevenue", saved.getId().toString(),
                "Escrow 10% fee recorded: " + feeAmount + " ETB", null);
        return saved;
    }

    public Map<String, Object> topUpConnects(UUID providerUserId, int connectsAmount, String paymentMethod) {
        return topUpConnects(providerUserId, connectsAmount, paymentMethod, null);
    }

    public Map<String, Object> topUpConnects(UUID providerUserId, int connectsAmount, String paymentMethod, String clientBaseUrl) {
        ProviderProfile profile = providerProfileRepository.findByUserId(providerUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Provider profile not found"));

        BigDecimal price = switch (connectsAmount) {
            case 10 -> new BigDecimal("50.00");
            case 20 -> new BigDecimal("90.00");
            case 25 -> new BigDecimal("100.00");
            case 50 -> new BigDecimal("180.00");
            case 60 -> new BigDecimal("200.00");
            case 100 -> new BigDecimal("320.00");
            default -> new BigDecimal(connectsAmount * 5); // 5 ETB per connect
        };

        // All payment methods (Chapa Aggregator, Telebirr, CBE Birr) are securely routed
        // through official hosted checkout rails with full verification
        String purpose = "CONNECTS_TOPUP:" + connectsAmount;
        String method = paymentMethod != null ? paymentMethod.toUpperCase() : "CHAPA";
        Map<String, Object> checkout = paymentService.initializeCheckout(null, null, providerUserId, price, purpose, method, clientBaseUrl);
        Map<String, Object> resp = new HashMap<>(checkout);
        resp.put("status", "PENDING_PAYMENT");
        resp.put("connectsAmount", connectsAmount);
        resp.put("price", price);
        resp.put("paymentMethod", method);
        resp.put("message", "Payment initiated. Please complete checkout on the secure gateway to receive your Connects.");
        return resp;
    }

    public Map<String, Object> verifyConnectsTopup(UUID providerUserId, String txRef) {
        return paymentService.verifyChapaPayment(txRef);
    }

    public Map<String, Object> promoteListingToFeatured(UUID seekerUserId, UUID listingId, String paymentMethod, String clientBaseUrl) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (!listing.getOwnerUserId().equals(seekerUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can promote this listing");
        }

        BigDecimal price = new BigDecimal("500.00");
        String purpose = "FEATURED_LISTING:" + listingId;
        String method = (paymentMethod != null && !paymentMethod.isBlank()) ? paymentMethod.toUpperCase() : "CHAPA";

        Map<String, Object> checkout = paymentService.initializeCheckout(null, null, seekerUserId, price, purpose, method, clientBaseUrl);
        Map<String, Object> resp = new HashMap<>(checkout);
        resp.put("status", "PENDING_PAYMENT");
        resp.put("listingId", listingId);
        resp.put("price", price);
        resp.put("paymentMethod", method);
        resp.put("message", "Payment initiated. Please complete checkout on the secure gateway to feature your listing.");
        return resp;
    }

    public Map<String, Object> promoteListingToFeatured(UUID seekerUserId, UUID listingId, String paymentMethod) {
        return promoteListingToFeatured(seekerUserId, listingId, paymentMethod, null);
    }

    public Map<String, Object> verifyListingPromotion(UUID seekerUserId, String txRef) {
        return paymentService.verifyChapaPayment(txRef, seekerUserId, false);
    }

    public Map<String, Object> subscribeToPro(UUID providerUserId, String paymentMethod) {
        return subscribeToPro(providerUserId, paymentMethod, null);
    }

    public Map<String, Object> subscribeToPro(UUID providerUserId, String paymentMethod, String clientBaseUrl) {
        ProviderProfile profile = providerProfileRepository.findByUserId(providerUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Provider profile not found"));

        BigDecimal price = new BigDecimal("299.00");

        // Route all Pro memberships through official hosted gateway
        String purpose = "PRO_SUBSCRIPTION";
        String method = paymentMethod != null ? paymentMethod.toUpperCase() : "CHAPA";
        Map<String, Object> checkout = paymentService.initializeCheckout(null, null, providerUserId, price, purpose, method, clientBaseUrl);
        Map<String, Object> resp = new HashMap<>(checkout);
        resp.put("status", "PENDING_PAYMENT");
        resp.put("price", price);
        resp.put("paymentMethod", method);
        resp.put("message", "Subscription checkout initiated. Please complete payment on the secure portal.");
        return resp;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMonetizationStats() {
        BigDecimal totalRevenue = revenueRepository.sumTotalRevenue();
        BigDecimal escrowCommission = revenueRepository.sumRevenueBySourceType("ESCROW_COMMISSION");
        BigDecimal connectsRevenue = revenueRepository.sumRevenueBySourceType("CONNECTS_TOPUP");
        BigDecimal featuredListingRevenue = revenueRepository.sumRevenueBySourceType("FEATURED_LISTING");
        BigDecimal proSubscriptionRevenue = revenueRepository.sumRevenueBySourceType("PRO_SUBSCRIPTION");
        List<PlatformRevenue> recent = revenueRepository.findAllByOrderByCreatedAtDesc().stream().limit(15).toList();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        stats.put("escrowCommissionRevenue", escrowCommission != null ? escrowCommission : BigDecimal.ZERO);
        stats.put("connectsRevenue", connectsRevenue != null ? connectsRevenue : BigDecimal.ZERO);
        stats.put("featuredListingRevenue", featuredListingRevenue != null ? featuredListingRevenue : BigDecimal.ZERO);
        stats.put("proSubscriptionRevenue", proSubscriptionRevenue != null ? proSubscriptionRevenue : BigDecimal.ZERO);
        stats.put("recentTransactions", recent);
        return stats;
    }
}
