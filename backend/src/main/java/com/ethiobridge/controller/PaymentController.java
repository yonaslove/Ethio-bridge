package com.ethiobridge.controller;

import com.ethiobridge.entity.*;
import com.ethiobridge.repository.AppUserRepository;
import com.ethiobridge.repository.PaymentTransactionRepository;
import com.ethiobridge.repository.ProviderPayoutRepository;
import com.ethiobridge.repository.ProviderPayoutSettingsRepository;
import com.ethiobridge.repository.WalletWithdrawalRepository;
import com.ethiobridge.service.AuditLogService;
import com.ethiobridge.service.ContractService;
import com.ethiobridge.service.EscrowLedgerService;
import com.ethiobridge.service.NotificationService;
import com.ethiobridge.service.PaymentService;
import com.ethiobridge.service.ReceiptPdfService;
import com.ethiobridge.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final UserService userService;
    private final ContractService contractService;
    private final EscrowLedgerService escrowLedgerService;

    private ProviderPayoutSettingsRepository payoutSettingsRepository;
    private PaymentTransactionRepository paymentTransactionRepository;
    private ProviderPayoutRepository providerPayoutRepository;
    private ReceiptPdfService receiptPdfService;
    private AppUserRepository appUserRepository;
    private AuditLogService auditLogService;
    private WalletWithdrawalRepository walletWithdrawalRepository;
    private NotificationService notificationService;

    public PaymentController(PaymentService paymentService,
                             UserService userService,
                             ContractService contractService,
                             EscrowLedgerService escrowLedgerService) {
        this.paymentService = paymentService;
        this.userService = userService;
        this.contractService = contractService;
        this.escrowLedgerService = escrowLedgerService;
    }

    @Autowired(required = false)
    public void setWalletDependencies(
            ProviderPayoutSettingsRepository payoutSettingsRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            ProviderPayoutRepository providerPayoutRepository,
            ReceiptPdfService receiptPdfService,
            AppUserRepository appUserRepository,
            AuditLogService auditLogService,
            WalletWithdrawalRepository walletWithdrawalRepository,
            NotificationService notificationService) {
        this.payoutSettingsRepository = payoutSettingsRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.providerPayoutRepository = providerPayoutRepository;
        this.receiptPdfService = receiptPdfService;
        this.appUserRepository = appUserRepository;
        this.auditLogService = auditLogService;
        this.walletWithdrawalRepository = walletWithdrawalRepository;
        this.notificationService = notificationService;
    }

    @GetMapping("/methods")
    public ResponseEntity<List<Map<String, Object>>> getAvailablePaymentMethods() {
        List<Map<String, Object>> methods = List.of(
                Map.of(
                        "id", "TELEBIRR",
                        "name", "Telebirr (ቴሌብር)",
                        "description", "Ethio telecom instant USSD & SuperApp QR (Min: 1 ETB, Max: 75,000 ETB)",
                        "type", "MOBILE_MONEY",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 75000,
                        "active", true
                ),
                Map.of(
                        "id", "CBE_BIRR",
                        "name", "CBEBirr (ሲቢኢ ብር)",
                        "description", "Commercial Bank of Ethiopia direct mobile money (Min: 1 ETB, Max: 150,000 ETB)",
                        "type", "MOBILE_MONEY",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 150000,
                        "active", true
                ),
                Map.of(
                        "id", "AWASH_BIRR",
                        "name", "AwashBirr (አዋሽ ብር)",
                        "description", "Awash Bank mobile wallet (Min: 1 ETB, Max: 600,000 ETB)",
                        "type", "MOBILE_MONEY",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 600000,
                        "active", true
                ),
                Map.of(
                        "id", "AWASH_BANK",
                        "name", "Awash Bank Direct",
                        "description", "Awash Bank account direct transfer (Min: 1 ETB, Unlimited)",
                        "type", "BANK_DIRECT",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 10000000,
                        "active", true
                ),
                Map.of(
                        "id", "COOPAY_EBIRR",
                        "name", "Coopay-Ebirr (ኮኦፕ-ኢብር)",
                        "description", "Cooperative Bank of Oromia mobile payment (Min: 1 ETB, Unlimited)",
                        "type", "MOBILE_MONEY",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 10000000,
                        "active", true
                ),
                Map.of(
                        "id", "MPESA",
                        "name", "M-Pesa (ኤም-ፔሳ)",
                        "description", "Safaricom Ethiopia mobile money (Min: 20 ETB, Max: 75,000 ETB)",
                        "type", "MOBILE_MONEY",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 20,
                        "maxAmount", 75000,
                        "active", true
                ),
                Map.of(
                        "id", "CARD",
                        "name", "Credit / Debit Card",
                        "description", "Visa & Mastercard domestic and international (Min: 10 ETB, Max: 500,000 ETB)",
                        "type", "CARD",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB", "USD"),
                        "minAmount", 10,
                        "maxAmount", 500000,
                        "active", true
                ),
                Map.of(
                        "id", "CBE_TRANSFER",
                        "name", "CBE Bank Transfer",
                        "description", "Commercial Bank of Ethiopia direct account transfer (Min: 1 ETB, Max: 9,999,999 ETB)",
                        "type", "BANK_DIRECT",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 9999999,
                        "active", true
                ),
                Map.of(
                        "id", "AMOLE",
                        "name", "Amole (Dashen Bank)",
                        "description", "Dashen Bank digital wallet (Min: 1 ETB, Unlimited)",
                        "type", "MOBILE_MONEY",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 10000000,
                        "active", true
                ),
                Map.of(
                        "id", "ENAT_BANK",
                        "name", "Enat Bank Direct",
                        "description", "Enat Bank account transfer (Min: 1 ETB, Unlimited)",
                        "type", "BANK_DIRECT",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 10000000,
                        "active", true
                ),
                Map.of(
                        "id", "AMHARA_BANK",
                        "name", "Amhara Bank Direct",
                        "description", "Amhara Bank mobile & account transfer (Min: 1 ETB, Unlimited)",
                        "type", "BANK_DIRECT",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 10000000,
                        "active", true
                ),
                Map.of(
                        "id", "COOP",
                        "name", "COOP Bank Direct",
                        "description", "Cooperative Bank of Oromia account transfer (Min: 1 ETB, Max: 1,000,000 ETB)",
                        "type", "BANK_DIRECT",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB"),
                        "minAmount", 1,
                        "maxAmount", 1000000,
                        "active", true
                ),
                Map.of(
                        "id", "PAYPAL",
                        "name", "PayPal",
                        "description", "PayPal international checkout via Chapa (Min: 10 ETB, Max: 500,000 ETB)",
                        "type", "DIGITAL_WALLET",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB", "USD"),
                        "minAmount", 10,
                        "maxAmount", 500000,
                        "active", true
                ),
                Map.of(
                        "id", "CHAPA",
                        "name", "Chapa Hosted Unified Portal",
                        "description", "Auto-select any available Ethiopian bank or wallet on checkout",
                        "type", "AGGREGATOR",
                        "mode", "CHAPA_TEST_MODE",
                        "supportedCurrencies", List.of("ETB", "USD"),
                        "minAmount", 1,
                        "maxAmount", 10000000,
                        "active", true
                )
        );
        return ResponseEntity.ok(methods);
    }

    @PostMapping("/chapa/initialize")
    public ResponseEntity<Map<String, Object>> initializeChapaPayment(
            Authentication auth,
            @RequestHeader(value = "Origin", required = false) String origin,
            @RequestHeader(value = "Referer", required = false) String referer,
            @RequestBody Map<String, Object> payload) {
        AppUser user = userService.getOrCreateCurrentUser(auth);

        BigDecimal amount = payload.get("amount") != null ? new BigDecimal(payload.get("amount").toString()) : new BigDecimal("100.00");
        String purpose = (String) payload.getOrDefault("purpose", "ESCROW_MILESTONE");
        UUID contractId = (payload.get("contractId") != null && !payload.get("contractId").toString().isBlank())
                ? UUID.fromString(payload.get("contractId").toString()) : null;
        UUID milestoneId = (payload.get("milestoneId") != null && !payload.get("milestoneId").toString().isBlank())
                ? UUID.fromString(payload.get("milestoneId").toString()) : null;

        String clientBaseUrl = (origin != null && !origin.isBlank()) ? origin : null;
        if (clientBaseUrl == null && referer != null && !referer.isBlank()) {
            try {
                java.net.URI uri = java.net.URI.create(referer);
                clientBaseUrl = uri.getScheme() + "://" + uri.getAuthority();
            } catch (Exception ignored) {}
        }
        if (clientBaseUrl == null && payload.get("clientUrl") != null) {
            clientBaseUrl = payload.get("clientUrl").toString();
        }

        String paymentMethod = (String) payload.getOrDefault("paymentMethod", "CHAPA");
        Map<String, Object> resp = paymentService.initializeCheckout(contractId, milestoneId, user.getId(), amount, purpose, paymentMethod, clientBaseUrl);
        return ResponseEntity.ok(resp);
    }

    /**
     * Chapa Webhook Endpoint: Asynchronous, cryptographically signed payment notification handler.
     * Verifies HMAC-SHA256 signature against CHAPA_WEBHOOK_SECRET and enforces idempotency.
     */
    @PostMapping("/chapa/webhook")
    public ResponseEntity<Map<String, Object>> handleChapaWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "Chapa-Signature", required = false) String chapaSig,
            @RequestHeader(value = "x-chapa-signature", required = false) String xChapaSig,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        String signature = (chapaSig != null && !chapaSig.isBlank()) ? chapaSig : xChapaSig;
        Map<String, Object> result = paymentService.processChapaWebhook(rawPayload, signature, idempotencyKey);
        return ResponseEntity.ok(result);
    }

    /**
     * Authenticated verification check for returned checkouts.
     * Enforces caller ownership check, state validation, and queries genuine Chapa Gateway API.
     */
    @GetMapping("/chapa/verify/{txRef}")
    public ResponseEntity<Map<String, Object>> verifyChapaTransaction(
            @PathVariable String txRef,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        boolean isAdmin = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        Map<String, Object> result = paymentService.verifyChapaPayment(txRef, user.getId(), isAdmin);
        if ("NOT_FOUND".equals(result.get("status"))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction reference not found: " + txRef);
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/chapa/sandbox-confirm/{txRef}")
    public ResponseEntity<Map<String, Object>> confirmSandboxCheckout(
            @PathVariable String txRef,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(paymentService.authorizeSandboxPayment(txRef, user.getId(), true));
    }

    @PostMapping("/chapa/sandbox-cancel/{txRef}")
    public ResponseEntity<Map<String, Object>> cancelSandboxCheckout(
            @PathVariable String txRef,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(paymentService.authorizeSandboxPayment(txRef, user.getId(), false));
    }

    @GetMapping("/contracts/{contractId}")
    public ResponseEntity<List<PaymentTransaction>> getContractTransactions(@PathVariable UUID contractId) {
        return ResponseEntity.ok(paymentService.getTransactionsByContract(contractId));
    }

    @GetMapping("/escrow/ledger/{contractId}")
    public ResponseEntity<List<EscrowLedgerEntry>> getContractEscrowLedger(@PathVariable UUID contractId) {
        return ResponseEntity.ok(escrowLedgerService.getContractLedger(contractId));
    }

    @GetMapping("/escrow/payouts/me")
    public ResponseEntity<List<ProviderPayout>> getMyProviderPayouts(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(escrowLedgerService.getProviderPayouts(user.getId()));
    }

    @PostMapping("/escrow/reconciliation")
    public ResponseEntity<EscrowReconciliationRecord> runEscrowReconciliation() {
        return ResponseEntity.ok(escrowLedgerService.reconcileEscrow());
    }

    @GetMapping("/escrow/reconciliation")
    public ResponseEntity<List<EscrowReconciliationRecord>> getReconciliationHistory() {
        return ResponseEntity.ok(escrowLedgerService.getReconciliationHistory());
    }

    @GetMapping("/me")
    public ResponseEntity<List<PaymentTransaction>> getMyPaymentTransactions(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        if (paymentTransactionRepository == null) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(paymentTransactionRepository.findByUserIdOrderByCreatedAtDesc(user.getId()));
    }

    @GetMapping("/payout-settings")
    public ResponseEntity<Map<String, Object>> getMyPayoutSettings(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        if (payoutSettingsRepository != null) {
            Optional<ProviderPayoutSettings> opt = payoutSettingsRepository.findById(user.getId());
            if (opt.isPresent()) {
                ProviderPayoutSettings s = opt.get();
                Map<String, Object> res = new HashMap<>();
                res.put("payoutMethod", s.getPayoutMethod());
                res.put("payoutAccount", s.getPayoutAccount());
                res.put("payoutAccountName", s.getPayoutAccountName());
                res.put("bankName", s.getBankName() != null ? s.getBankName() : "");
                res.put("verified", s.isVerified());
                res.put("updatedAt", s.getUpdatedAt());
                return ResponseEntity.ok(res);
            }
        }
        return ResponseEntity.ok(Map.of(
                "payoutMethod", "TELEBIRR",
                "payoutAccount", user.getPhoneNumber() != null ? user.getPhoneNumber() : "",
                "payoutAccountName", user.getFullName() != null ? user.getFullName() : "",
                "bankName", "",
                "verified", false
        ));
    }

    @PutMapping("/payout-settings")
    public ResponseEntity<Map<String, Object>> saveMyPayoutSettings(
            @RequestBody Map<String, String> body,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String method = body.getOrDefault("payoutMethod", "TELEBIRR").trim().toUpperCase();
        String account = body.getOrDefault("payoutAccount", "").trim();
        String accountName = body.getOrDefault("payoutAccountName", user.getFullName() != null ? user.getFullName() : "").trim();
        String bankName = body.getOrDefault("bankName", "").trim();

        if (account.isBlank() || accountName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payout account number/phone and account holder name are required");
        }
        if ("TELEBIRR".equals(method) && !account.matches("^(\\+?251|0)?[79]\\d{8}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid Ethiopian Telebirr phone number (e.g. 0911223344)");
        }

        ProviderPayoutSettings saved = new ProviderPayoutSettings(user.getId(), method, account, accountName, bankName.isEmpty() ? null : bankName);
        saved.setVerified(user.isVerified());
        if (payoutSettingsRepository != null) {
            saved = payoutSettingsRepository.save(saved);
        }
        if (auditLogService != null) {
            auditLogService.log(user.getId(), "PAYOUT_SETTINGS_UPDATED", "ProviderPayoutSettings", user.getId().toString(),
                    "Updated payout rail to " + method + " (" + account + ")", null);
        }

        Map<String, Object> res = new HashMap<>();
        res.put("payoutMethod", saved.getPayoutMethod());
        res.put("payoutAccount", saved.getPayoutAccount());
        res.put("payoutAccountName", saved.getPayoutAccountName());
        res.put("bankName", saved.getBankName() != null ? saved.getBankName() : "");
        res.put("verified", saved.isVerified());
        res.put("updatedAt", saved.getUpdatedAt());
        return ResponseEntity.ok(res);
    }

    @GetMapping("/receipt/{ref}/pdf")
    public ResponseEntity<byte[]> downloadReceiptPdf(@PathVariable String ref, Authentication auth) {
        AppUser caller = userService.getOrCreateCurrentUser(auth);
        boolean isAdmin = auth != null && auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        if (receiptPdfService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "PDF generator unavailable");
        }

        byte[] pdfBytes = null;

        if (paymentTransactionRepository != null) {
            Optional<PaymentTransaction> txOpt = paymentTransactionRepository.findByTransactionRef(ref);
            if (txOpt.isPresent()) {
                PaymentTransaction tx = txOpt.get();
                if (!tx.getUserId().equals(caller.getId()) && !isAdmin) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to download this receipt");
                }
                AppUser owner = appUserRepository != null ? appUserRepository.findById(tx.getUserId()).orElse(caller) : caller;
                pdfBytes = receiptPdfService.buildReceiptPdf(
                        "Payment Transaction Receipt",
                        tx.getTransactionRef(),
                        tx.getCreatedAt() != null ? tx.getCreatedAt().toString() : "",
                        owner.getFullName(),
                        owner.getEmail(),
                        tx.getPaymentMethod(),
                        tx.getContractId() != null ? "Contract " + tx.getContractId().toString().substring(0, 8) : "Marketplace Checkout",
                        tx.getAmount().toPlainString(),
                        null,
                        tx.getAmount().toPlainString(),
                        tx.getStatus(),
                        "EthioBridge payment processed via " + tx.getPaymentMethod()
                );
            }
        }

        if (pdfBytes == null && providerPayoutRepository != null) {
            Optional<ProviderPayout> pOpt = providerPayoutRepository.findByPayoutReference(ref);
            if (pOpt.isPresent()) {
                ProviderPayout p = pOpt.get();
                if (!p.getProviderUserId().equals(caller.getId()) && !isAdmin) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to download this payout receipt");
                }
                AppUser prov = appUserRepository != null ? appUserRepository.findById(p.getProviderUserId()).orElse(caller) : caller;
                pdfBytes = receiptPdfService.buildReceiptPdf(
                        "Provider Escrow Disbursement Receipt",
                        p.getPayoutReference(),
                        (p.getSettledAt() != null ? p.getSettledAt() : p.getCreatedAt()).toString(),
                        prov.getFullName(),
                        prov.getEmail(),
                        p.getPayoutMethod(),
                        p.getPayoutAccount(),
                        p.getGrossAmount().toPlainString(),
                        p.getFeeAmount().toPlainString(),
                        p.getNetAmount().toPlainString(),
                        p.getStatus(),
                        "Milestone escrow settlement after 10% EthioBridge service fee"
                );
            }
        }

        if (pdfBytes == null && walletWithdrawalRepository != null) {
            Optional<WalletWithdrawal> wOpt = walletWithdrawalRepository.findByTransferRef(ref);
            if (wOpt.isPresent()) {
                WalletWithdrawal w = wOpt.get();
                if (!w.getProviderUserId().equals(caller.getId()) && !isAdmin) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to download this withdrawal receipt");
                }
                AppUser prov = appUserRepository != null ? appUserRepository.findById(w.getProviderUserId()).orElse(caller) : caller;
                pdfBytes = receiptPdfService.buildReceiptPdf(
                        "Provider Wallet Withdrawal Receipt",
                        w.getTransferRef(),
                        (w.getSettledAt() != null ? w.getSettledAt() : w.getCreatedAt()).toString(),
                        prov.getFullName(),
                        prov.getEmail(),
                        w.getPayoutMethod(),
                        w.getPayoutAccount() + " (" + w.getPayoutAccountName() + ")",
                        w.getAmount().toPlainString(),
                        null,
                        w.getAmount().toPlainString(),
                        w.getStatus(),
                        "Direct payout withdrawal to verified " + w.getPayoutMethod() + " account"
                );
            }
        }

        if (pdfBytes == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Receipt reference not found: " + ref);
        }

        String safeFile = ref.replaceAll("[^a-zA-Z0-9._-]", "_");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"EthioBridge-Receipt-" + safeFile + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/wallet/summary")
    public ResponseEntity<Map<String, Object>> getWalletSummary(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        List<ProviderPayout> payouts = escrowLedgerService.getProviderPayouts(user.getId());
        BigDecimal totalEarned = payouts.stream()
                .filter(p -> "SETTLED".equalsIgnoreCase(p.getStatus()))
                .map(ProviderPayout::getNetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<WalletWithdrawal> withdrawals = walletWithdrawalRepository != null
                ? walletWithdrawalRepository.findByProviderUserIdOrderByCreatedAtDesc(user.getId())
                : List.of();

        BigDecimal totalWithdrawn = withdrawals.stream()
                .filter(w -> !"FAILED".equalsIgnoreCase(w.getStatus()))
                .map(WalletWithdrawal::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal availableBalance = totalEarned.subtract(totalWithdrawn).max(BigDecimal.ZERO);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalNetEarnings", totalEarned);
        summary.put("totalWithdrawn", totalWithdrawn);
        summary.put("availableBalance", availableBalance);
        summary.put("currency", "ETB");
        summary.put("withdrawalsCount", withdrawals.size());
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/withdrawals")
    public ResponseEntity<List<WalletWithdrawal>> getMyWithdrawals(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        if (walletWithdrawalRepository == null) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(walletWithdrawalRepository.findByProviderUserIdOrderByCreatedAtDesc(user.getId()));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<WalletWithdrawal> requestWithdrawal(
            @RequestBody Map<String, Object> body,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        if (walletWithdrawalRepository == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Withdrawal service unavailable");
        }
        if (body.get("amount") == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Withdrawal amount is required");
        }
        BigDecimal amount = new BigDecimal(body.get("amount").toString()).setScale(2, java.math.RoundingMode.HALF_UP);
        if (amount.compareTo(new BigDecimal("10.00")) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum withdrawal amount is 10.00 ETB");
        }

        BigDecimal totalEarned = escrowLedgerService.getProviderPayouts(user.getId()).stream()
                .filter(p -> "SETTLED".equalsIgnoreCase(p.getStatus()))
                .map(ProviderPayout::getNetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalWithdrawn = walletWithdrawalRepository.findByProviderUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(w -> !"FAILED".equalsIgnoreCase(w.getStatus()))
                .map(WalletWithdrawal::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal available = totalEarned.subtract(totalWithdrawn);

        if (amount.compareTo(available) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Requested withdrawal (" + amount + " ETB) exceeds available wallet balance (" + available.max(BigDecimal.ZERO) + " ETB)");
        }

        ProviderPayoutSettings savedSettings = payoutSettingsRepository != null
                ? payoutSettingsRepository.findById(user.getId()).orElse(null)
                : null;
        String method = body.get("payoutMethod") != null ? body.get("payoutMethod").toString().trim().toUpperCase()
                : (savedSettings != null ? savedSettings.getPayoutMethod() : "TELEBIRR");
        String account = body.get("payoutAccount") != null ? body.get("payoutAccount").toString().trim()
                : (savedSettings != null ? savedSettings.getPayoutAccount() : user.getPhoneNumber());
        String accountName = body.get("payoutAccountName") != null ? body.get("payoutAccountName").toString().trim()
                : (savedSettings != null ? savedSettings.getPayoutAccountName() : user.getFullName());
        String bankName = body.get("bankName") != null ? body.get("bankName").toString().trim()
                : (savedSettings != null ? savedSettings.getBankName() : null);

        if (account == null || account.isBlank() || accountName == null || accountName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please configure your Telebirr, CBE Birr, or Bank payout account before withdrawing");
        }

        String transferRef = "WDR-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        WalletWithdrawal withdrawal = new WalletWithdrawal(user.getId(), amount, method, account, accountName, bankName, transferRef);
        withdrawal = paymentService.executeWithdrawalTransfer(withdrawal);
        withdrawal = walletWithdrawalRepository.save(withdrawal);

        if (auditLogService != null) {
            auditLogService.log(user.getId(), "WALLET_WITHDRAWAL", "WalletWithdrawal", withdrawal.getId().toString(),
                    "Amount: " + amount + " ETB via " + method + " (" + account + "), status: " + withdrawal.getStatus(), null);
        }
        if (notificationService != null && !"FAILED".equalsIgnoreCase(withdrawal.getStatus())) {
            notificationService.sendNotification(
                    user.getId(),
                    "Withdrawal Initiated (" + amount + " ETB)",
                    "Your withdrawal request (" + transferRef + ") via " + method + " to " + account + " is " + withdrawal.getStatus() + ".",
                    "PAYMENT",
                    "/wallet"
            );
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(withdrawal);
    }
}
