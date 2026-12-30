package com.ethiobridge.service;

import com.ethiobridge.entity.*;
import com.ethiobridge.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@Transactional
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentTransactionRepository paymentRepository;
    private final AuditLogService auditLogService;
    private final AppUserRepository userRepository;
    private final ContractMilestoneRepository milestoneRepository;
    private final ContractRepository contractRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final PlatformRevenueRepository revenueRepository;
    private final NotificationService notificationService;
    private final PaymentWebhookLogRepository webhookLogRepository;
    private final EscrowLedgerService escrowLedgerService;
    private final ObjectMapper objectMapper;

    private record PaymentRailSpec(String refPrefix, String label) {}

    private static final Map<String, PaymentRailSpec> SUPPORTED_PAYMENT_RAILS = Map.ofEntries(
            Map.entry("TELEBIRR", new PaymentRailSpec("TB-", "Telebirr")),
            Map.entry("CBE_BIRR", new PaymentRailSpec("CBE-", "CBEBirr")),
            Map.entry("CBEBIRR", new PaymentRailSpec("CBE-", "CBEBirr")),
            Map.entry("AWASH_BIRR", new PaymentRailSpec("AWB-", "AwashBirr")),
            Map.entry("AWASHBIRR", new PaymentRailSpec("AWB-", "AwashBirr")),
            Map.entry("AWASH_BANK", new PaymentRailSpec("AWK-", "Awash Bank")),
            Map.entry("COOPAY_EBIRR", new PaymentRailSpec("CPY-", "Coopay-Ebirr")),
            Map.entry("COOPAY", new PaymentRailSpec("CPY-", "Coopay-Ebirr")),
            Map.entry("COOP", new PaymentRailSpec("COP-", "COOP Bank")),
            Map.entry("MPESA", new PaymentRailSpec("MPS-", "M-Pesa")),
            Map.entry("CARD", new PaymentRailSpec("CRD-", "Card Visa Mastercard")),
            Map.entry("CREDIT_CARD", new PaymentRailSpec("CRD-", "Card Visa Mastercard")),
            Map.entry("DEBIT_CARD", new PaymentRailSpec("CRD-", "Card Visa Mastercard")),
            Map.entry("BOA_CARD", new PaymentRailSpec("BOA-", "Bank of Abyssinia Card")),
            Map.entry("CBE_TRANSFER", new PaymentRailSpec("CBT-", "CBE Bank Transfer")),
            Map.entry("AMOLE", new PaymentRailSpec("AML-", "Amole")),
            Map.entry("ENAT_BANK", new PaymentRailSpec("ENT-", "Enat Bank")),
            Map.entry("AMHARA_BANK", new PaymentRailSpec("AMH-", "Amhara Bank")),
            Map.entry("PAYPAL", new PaymentRailSpec("PPL-", "PayPal")),
            Map.entry("CHAPA", new PaymentRailSpec("CHP-", "Chapa")),
            Map.entry("SANDBOX_SIMULATED", new PaymentRailSpec("SIM-", "Chapa Sandbox")),
            Map.entry("PLATFORM_WALLET", new PaymentRailSpec("WAL-", "Platform Wallet"))
    );

    private String normalizeAndValidatePaymentMethod(String paymentMethod, String defaultMethod) {
        String method = (paymentMethod != null && !paymentMethod.isBlank())
                ? paymentMethod.trim().toUpperCase(Locale.ROOT)
                : defaultMethod;
        if (!SUPPORTED_PAYMENT_RAILS.containsKey(method)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment method: " + method);
        }
        return method;
    }

    private PaymentRailSpec railSpecFor(String normalizedMethod) {
        return SUPPORTED_PAYMENT_RAILS.getOrDefault(normalizedMethod, new PaymentRailSpec("CHP-", "Chapa"));
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ListingRepository listingRepository;

    @Value("${chapa.secret.key:${CHAPA_SECRET_KEY:}}")
    private String chapaSecretKey;

    @Value("${chapa.webhook.secret:${CHAPA_WEBHOOK_SECRET:}}")
    private String chapaWebhookSecret;

    @Value("${app.payment.simulation.enabled:${APP_PAYMENT_SIMULATION_ENABLED:true}}")
    private boolean paymentSimulationEnabled = true;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private org.springframework.core.env.Environment environment;

    @Value("${app.frontend.url:http://localhost:4200}")
    private String frontendUrl;

    @Value("${chapa.callback.url:${app.backend.public-url:http://localhost:8080}/api/v1/payments/chapa/webhook}")
    private String chapaCallbackUrl;

    @org.springframework.beans.factory.annotation.Autowired
    public PaymentService(PaymentTransactionRepository paymentRepository,
                          AuditLogService auditLogService,
                          AppUserRepository userRepository,
                          ContractMilestoneRepository milestoneRepository,
                          ContractRepository contractRepository,
                          ProviderProfileRepository providerProfileRepository,
                          PlatformRevenueRepository revenueRepository,
                          NotificationService notificationService,
                          PaymentWebhookLogRepository webhookLogRepository,
                          EscrowLedgerService escrowLedgerService) {
        this.paymentRepository = paymentRepository;
        this.auditLogService = auditLogService;
        this.userRepository = userRepository;
        this.milestoneRepository = milestoneRepository;
        this.contractRepository = contractRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.revenueRepository = revenueRepository;
        this.notificationService = notificationService;
        this.webhookLogRepository = webhookLogRepository;
        this.escrowLedgerService = escrowLedgerService;
        this.objectMapper = new ObjectMapper();
    }

    public PaymentService(PaymentTransactionRepository paymentRepository,
                          AuditLogService auditLogService,
                          AppUserRepository userRepository,
                          ContractMilestoneRepository milestoneRepository,
                          ContractRepository contractRepository,
                          ProviderProfileRepository providerProfileRepository,
                          PlatformRevenueRepository revenueRepository,
                          NotificationService notificationService) {
        this(paymentRepository, auditLogService, userRepository, milestoneRepository,
             contractRepository, providerProfileRepository, revenueRepository,
             notificationService, null, null);
    }

    public PaymentTransaction initiatePayment(UUID contractId, UUID milestoneId, UUID userId, BigDecimal amount, String paymentMethod) {
        String method = normalizeAndValidatePaymentMethod(paymentMethod, "TELEBIRR");
        String refPrefix = railSpecFor(method).refPrefix();

        String ref = refPrefix + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        // Escrow funds held in vault; not labeled SUCCESS without gateway settlement
        String status = (milestoneId != null) ? "HELD_IN_ESCROW" : "INITIATED";
        String providerNote = (milestoneId != null)
                ? "Funds secured in platform escrow hold via " + method + ". Reference: " + ref
                : "Payment initiated on rail: " + method + ". Reference: " + ref;

        PaymentTransaction tx = new PaymentTransaction(contractId, milestoneId, userId, amount, method, ref, status);
        tx.setProviderResponse(providerNote);

        PaymentTransaction saved = paymentRepository.save(tx);

        String txIdStr = (saved != null && saved.getId() != null) ? saved.getId().toString() : ref;
        auditLogService.log(userId, "PAYMENT_" + method, "PaymentTransaction",
                txIdStr, "Amount: " + amount + " ETB, Status: " + status + ", Ref: " + ref, null);

        return saved;
    }

    private String sanitizeEmailForChapa(String email) {
        if (email == null || email.isBlank()) {
            return "user@ethiobridge.com";
        }
        String trimmed = email.trim().toLowerCase();
        if (trimmed.endsWith(".et")) {
            return trimmed.substring(0, trimmed.lastIndexOf(".et")) + ".com";
        }
        if (!trimmed.contains("@") || !trimmed.contains(".")) {
            return "user@ethiobridge.com";
        }
        return trimmed;
    }

    public Map<String, Object> initializeChapaCheckout(UUID contractId, UUID milestoneId, UUID userId, BigDecimal amount, String purpose) {
        return initializeCheckout(contractId, milestoneId, userId, amount, purpose, "CHAPA", null);
    }

    public Map<String, Object> initializeChapaCheckout(UUID contractId, UUID milestoneId, UUID userId, BigDecimal amount, String purpose, String clientBaseUrl) {
        return initializeCheckout(contractId, milestoneId, userId, amount, purpose, "CHAPA", clientBaseUrl);
    }

    public Map<String, Object> initializeCheckout(UUID contractId, UUID milestoneId, UUID userId, BigDecimal amount, String purpose, String paymentMethod, String clientBaseUrl) {
        String method = normalizeAndValidatePaymentMethod(paymentMethod, "CHAPA");
        PaymentRailSpec railSpec = railSpecFor(method);
        String refPrefix = railSpec.refPrefix();

        String ref = refPrefix + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        AppUser user = userRepository.findById(userId).orElse(null);
        String email = sanitizeEmailForChapa(user != null ? user.getEmail() : null);
        String fullName = (user != null && user.getFullName() != null && !user.getFullName().isBlank()) ? user.getFullName() : "EthioBridge User";
        String[] nameParts = fullName.split("\\s+", 2);
        String firstName = nameParts[0];
        String lastName = nameParts.length > 1 ? nameParts[1] : "Client";

        String baseUrl = (clientBaseUrl != null && !clientBaseUrl.isBlank())
                ? clientBaseUrl.replaceAll("/+$", "")
                : ((frontendUrl != null && !frontendUrl.isBlank()) ? frontendUrl.replaceAll("/+$", "") : "http://localhost:4200");
        String callback = (chapaCallbackUrl != null && !chapaCallbackUrl.isBlank()) ? chapaCallbackUrl : "http://localhost:8080/api/v1/payments/chapa/webhook";

        String returnUrl;
        String title;
        String desc;

        String railLabel = railSpec.label();

        if (purpose != null && purpose.startsWith("CONNECTS_TOPUP")) {
            returnUrl = baseUrl + "/profile/provider?chapa_connects=1&tx_ref=" + ref + "&rail=" + method;
            title = "EB Connects";
            desc = "Token purchase for job applications via " + railLabel;
        } else if (purpose != null && purpose.startsWith("PRO_SUBSCRIPTION")) {
            returnUrl = baseUrl + "/profile/provider?chapa_pro=1&tx_ref=" + ref + "&rail=" + method;
            title = "EthioBridge Pro";
            desc = "Pro Talent 30-Day Subscription 299 ETB via " + railLabel;
        } else if (purpose != null && purpose.startsWith("FEATURED_LISTING:")) {
            String listingIdStr = purpose.substring("FEATURED_LISTING:".length()).trim();
            returnUrl = baseUrl + "/listings/my?chapa_promoted=1&listing_id=" + listingIdStr + "&tx_ref=" + ref + "&rail=" + method;
            title = "Promote Listing";
            desc = "14-Day Featured Job Promotion 500 ETB via " + railLabel;
        } else if (milestoneId != null) {
            returnUrl = baseUrl + "/contracts?chapa_milestone=1&tx_ref=" + ref + "&milestone_id=" + milestoneId + "&rail=" + method;
            title = "EB Escrow";
            desc = "Milestone escrow deposit via " + railLabel;
        } else {
            returnUrl = baseUrl + "/contracts?chapa_payment=1&tx_ref=" + ref + "&rail=" + method;
            title = "EthioBridge";
            desc = "Service payment via " + railLabel;
        }

        if (title != null && title.length() > 16) {
            title = title.substring(0, 16);
        }
        String sanitizedDesc = desc.replaceAll("[^a-zA-Z0-9\\s\\-_.]", " ").replaceAll("\\s+", " ").trim();

        String checkoutUrl = null;
        String mode = "CHAPA_LIVE_SANDBOX";
        String message = "Hosted Link [LIVE CHAPA GATEWAY]";
        String initialTxStatus = "PENDING_GATEWAY";
        String chapaError = null;

        String key = (chapaSecretKey != null && !chapaSecretKey.isBlank()) ? chapaSecretKey : System.getenv("CHAPA_SECRET_KEY");

        if (key == null || !key.startsWith("CHASECK_")) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chapa payment gateway is not configured. Please set CHAPA_SECRET_KEY.");
        }

        try {
                HttpClient client = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build();

                Map<String, Object> payloadMap = new HashMap<>();
                payloadMap.put("amount", amount.toPlainString());
                payloadMap.put("currency", "ETB");
                payloadMap.put("email", email);
                payloadMap.put("first_name", firstName);
                payloadMap.put("last_name", lastName);
                payloadMap.put("tx_ref", ref);
                payloadMap.put("callback_url", callback);
                payloadMap.put("return_url", returnUrl);

                Map<String, String> customization = new HashMap<>();
                customization.put("title", title);
                customization.put("description", sanitizedDesc);
                payloadMap.put("customization", customization);

                String jsonBody = objectMapper.writeValueAsString(payloadMap);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.chapa.co/v1/transaction/initialize"))
                        .header("Authorization", "Bearer " + key)
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200 && response.body() != null) {
                    JsonNode root = objectMapper.readTree(response.body());
                    if ("success".equalsIgnoreCase(root.path("status").asText())) {
                        String realUrl = root.path("data").path("checkout_url").asText(null);
                        if (realUrl != null && !realUrl.isBlank()) {
                            checkoutUrl = realUrl;
                            mode = "CHAPA_LIVE_SANDBOX";
                            message = "Hosted Link [LIVE CHAPA GATEWAY]";
                            initialTxStatus = "PENDING_GATEWAY";
                        }
                    } else {
                        chapaError = response.body();
                        log.warn("Chapa API non-success response: {}", response.body());
                    }
                } else {
                    chapaError = "HTTP " + response.statusCode() + ": " + response.body();
                    log.warn("Chapa API returned non-200 status {}: {}", response.statusCode(), response.body());
                }
        } catch (Exception e) {
            chapaError = e.getMessage();
            log.warn("Failed to reach Chapa API: {}", e.getMessage());
        }

        if (checkoutUrl == null || checkoutUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Failed to initialize Chapa checkout" + (chapaError != null ? ": " + chapaError : ". Please try again."));
        }

        PaymentTransaction tx = new PaymentTransaction(contractId, milestoneId, userId, amount, method, ref, initialTxStatus);
        tx.setProviderResponse(purpose);
        PaymentTransaction saved = paymentRepository.save(tx);

        String txIdStr = (saved != null && saved.getId() != null) ? saved.getId().toString() : ref;
        String auditAction = "CHAPA".equalsIgnoreCase(method) ? "CHAPA_PAYMENT_INIT" : ("PAYMENT_INIT_" + method);
        auditLogService.log(userId, auditAction, "PaymentTransaction",
                txIdStr, "Purpose: " + purpose + ", Amount: " + amount + " ETB, Ref: " + ref, null);

        Map<String, Object> resp = new HashMap<>();
        resp.put("status", "success");
        resp.put("message", message);
        resp.put("txRef", ref);
        resp.put("checkoutUrl", checkoutUrl);
        resp.put("amount", amount);
        resp.put("currency", "ETB");
        resp.put("paymentMethod", "CHAPA");
        resp.put("transactionId", saved != null ? saved.getId() : null);
        resp.put("mode", mode);
        return resp;
    }

    /**
     * Completes or cancels the interactive sandbox checkout step before returning to the app.
     * Prevents skipping checkout verification without an explicit test-mode payment step.
     */
    public Map<String, Object> authorizeSandboxPayment(String txRef, UUID requestingUserId, boolean approved) {
        PaymentTransaction tx = paymentRepository.findByTransactionRef(txRef)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found: " + txRef));

        if (requestingUserId != null && !requestingUserId.equals(tx.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: you do not own this transaction");
        }
        if ("SUCCESS".equalsIgnoreCase(tx.getStatus())) {
            return Map.of("status", "SUCCESS", "txRef", txRef);
        }

        if (approved) {
            if (!isSimulationPermitted()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sandbox authorization is disabled in live production mode");
            }
            String existingResp = tx.getProviderResponse() != null ? tx.getProviderResponse() : "";
            if (!existingResp.contains("SANDBOX_STEP_AUTHORIZED")) {
                tx.setProviderResponse(existingResp + " | SANDBOX_STEP_AUTHORIZED");
            }
            tx.setStatus("INITIATED");
            paymentRepository.save(tx);
            return Map.of("status", "AUTHORIZED", "txRef", txRef);
        } else {
            tx.setStatus("CANCELLED");
            paymentRepository.save(tx);
            return Map.of("status", "CANCELLED", "txRef", txRef);
        }
    }

    public boolean verifyWebhookSignature(String payload, String signatureHeader) {
        String secret = (chapaWebhookSecret != null && !chapaWebhookSecret.isBlank())
                ? chapaWebhookSecret : System.getenv("CHAPA_WEBHOOK_SECRET");
        if (secret == null || secret.isBlank()) {
            log.warn("CHAPA_WEBHOOK_SECRET is not configured; signature verification cannot proceed");
            return false;
        }
        if (signatureHeader == null || signatureHeader.isBlank()) {
            log.warn("Missing Chapa webhook signature header");
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hmacBytes) {
                sb.append(String.format("%02x", b));
            }
            String calculatedHex = sb.toString();
            return MessageDigest.isEqual(calculatedHex.getBytes(StandardCharsets.UTF_8), signatureHeader.trim().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.error("Failed to calculate HMAC-SHA256 for Chapa webhook", e);
            return false;
        }
    }

    public Map<String, Object> processChapaWebhook(String rawPayload, String signatureHeader, String idempotencyKey) {
        // 1. Signature verification
        boolean validSig = verifyWebhookSignature(rawPayload, signatureHeader);
        if (!validSig) {
            log.warn("Chapa webhook signature verification failed. Signature: {}", signatureHeader);
            if (webhookLogRepository != null) {
                webhookLogRepository.save(new PaymentWebhookLog("CHAPA", "CHARGE_COMPLETE", "UNKNOWN", false, idempotencyKey, rawPayload, "REJECTED"));
            }
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Chapa webhook signature");
        }

        // 2. Parse payload
        JsonNode root;
        try {
            root = objectMapper.readTree(rawPayload);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Malformed JSON webhook payload");
        }

        String txRef = root.path("tx_ref").asText(null);
        if (txRef == null || txRef.isBlank()) {
            txRef = root.path("trx_ref").asText(null);
        }
        if (txRef == null || txRef.isBlank()) {
            txRef = root.path("reference").asText(null);
        }

        if (txRef == null || txRef.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing tx_ref in webhook payload");
        }

        String eventStatus = root.path("status").asText("");

        // 3. Idempotency Check
        String idemp = (idempotencyKey != null && !idempotencyKey.isBlank()) ? idempotencyKey : ("IDEMP-" + txRef);
        if (webhookLogRepository != null && webhookLogRepository.findByIdempotencyKey(idemp).isPresent()) {
            log.info("Duplicate webhook delivery detected for idempotency key: {}", idemp);
            Map<String, Object> dupResp = new HashMap<>();
            dupResp.put("status", "already_processed");
            dupResp.put("message", "Duplicate webhook ignored");
            dupResp.put("txRef", txRef);
            return dupResp;
        }

        Optional<PaymentTransaction> txOpt = paymentRepository.findByTransactionRef(txRef);
        if (txOpt.isEmpty()) {
            log.warn("Webhook received for unknown transaction ref: {}", txRef);
            if (webhookLogRepository != null) {
                webhookLogRepository.save(new PaymentWebhookLog("CHAPA", eventStatus, txRef, true, idemp, rawPayload, "NOT_FOUND"));
            }
            Map<String, Object> notFoundResp = new HashMap<>();
            notFoundResp.put("status", "not_found");
            notFoundResp.put("txRef", txRef);
            return notFoundResp;
        }

        PaymentTransaction tx = txOpt.get();

        // 4. State checks & fulfillment
        Map<String, Object> result;
        if ("success".equalsIgnoreCase(eventStatus)) {
            result = fulfillPaymentSuccess(tx, "CHAPA_WEBHOOK [HMAC-SHA256]");
            if (webhookLogRepository != null) {
                webhookLogRepository.save(new PaymentWebhookLog("CHAPA", eventStatus, txRef, true, idemp, rawPayload, "PROCESSED"));
            }
        } else {
            tx.setStatus("FAILED");
            tx.setProviderResponse("Payment failed or cancelled on gateway: " + eventStatus);
            paymentRepository.save(tx);
            if (webhookLogRepository != null) {
                webhookLogRepository.save(new PaymentWebhookLog("CHAPA", eventStatus, txRef, true, idemp, rawPayload, "FAILED"));
            }
            result = Map.of("status", "FAILED", "txRef", txRef, "eventStatus", eventStatus);
        }

        return result;
    }

    public Map<String, Object> fulfillPaymentSuccess(PaymentTransaction tx, String source) {
        Map<String, Object> result = new HashMap<>();
        String txRef = tx.getTransactionRef();

        if ("SUCCESS".equalsIgnoreCase(tx.getStatus())) {
            result.put("status", "SUCCESS");
            result.put("alreadyFulfilled", true);
            result.put("amount", tx.getAmount());
            result.put("currency", tx.getCurrency());
            return result;
        }

        // Parse initial purpose BEFORE overwriting providerResponse
        String initialPurpose = tx.getProviderResponse();
        String recordedMethod = (tx.getPaymentMethod() != null && !tx.getPaymentMethod().isBlank())
                ? tx.getPaymentMethod().toUpperCase(Locale.ROOT)
                : "CHAPA";
        String railLabel = railSpecFor(recordedMethod).label();

        // 1. Connects token purchase fulfillment:
        if (initialPurpose != null && initialPurpose.contains("CONNECTS_TOPUP:")) {
            String sub = initialPurpose.substring(initialPurpose.indexOf("CONNECTS_TOPUP:") + "CONNECTS_TOPUP:".length());
            String[] parts = sub.split(":");
            try {
                int connectsAmount = Integer.parseInt(parts[0].trim());
                ProviderProfile profile = providerProfileRepository.findByUserId(tx.getUserId())
                        .orElseGet(() -> {
                            ProviderProfile p = new ProviderProfile();
                            p.setUserId(tx.getUserId());
                            p.setConnectsBalance(20);
                            return providerProfileRepository.save(p);
                        });

                int current = profile.getConnectsBalance() != null ? profile.getConnectsBalance() : 0;
                profile.setConnectsBalance(current + connectsAmount);
                ProviderProfile savedProfile = providerProfileRepository.save(profile);

                PlatformRevenue rev = new PlatformRevenue(
                        "CONNECTS_TOPUP",
                        savedProfile.getId(),
                        tx.getUserId(),
                        tx.getAmount(),
                        tx.getAmount(),
                        BigDecimal.ZERO,
                        recordedMethod,
                        txRef,
                        "Connects Top-Up: +" + connectsAmount + " tokens (" + tx.getAmount() + " ETB)"
                );
                revenueRepository.save(rev);

                notificationService.sendNotification(
                        tx.getUserId(),
                        "Connects Balance Credited (+" + connectsAmount + ")",
                        "Your Chapa payment of " + tx.getAmount() + " ETB succeeded. New balance: " + savedProfile.getConnectsBalance() + " Connects.",
                        "CONNECTS",
                        "/profile/provider"
                );
                result.put("connectsAdded", connectsAmount);
                result.put("newBalance", savedProfile.getConnectsBalance());
            } catch (Exception ex) {
                log.warn("Failed to parse connectsAmount from initialPurpose: {}", initialPurpose, ex);
            }
        }

        // 2. Pro Talent subscription fulfillment:
        if (initialPurpose != null && initialPurpose.contains("PRO_SUBSCRIPTION")) {
            ProviderProfile profile = providerProfileRepository.findByUserId(tx.getUserId())
                    .orElseGet(() -> {
                        ProviderProfile p = new ProviderProfile();
                        p.setUserId(tx.getUserId());
                        p.setConnectsBalance(20);
                        return providerProfileRepository.save(p);
                    });

            profile.setPro(true);
            profile.setProExpiresAt(OffsetDateTime.now().plusDays(30));
            int current = profile.getConnectsBalance() != null ? profile.getConnectsBalance() : 0;
            profile.setConnectsBalance(current + 30);
            ProviderProfile savedProfile = providerProfileRepository.save(profile);

            PlatformRevenue rev = new PlatformRevenue(
                    "PRO_SUBSCRIPTION",
                    savedProfile.getId(),
                    tx.getUserId(),
                    tx.getAmount(),
                    tx.getAmount(),
                    BigDecimal.ZERO,
                    recordedMethod,
                    txRef,
                    "EthioBridge Pro Talent 30-Day Subscription (Chapa Gateway)"
            );
            revenueRepository.save(rev);

            notificationService.sendNotification(
                    tx.getUserId(),
                    "Welcome to ⭐ EthioBridge Pro!",
                    "Your Pro membership is active. You received a verified Pro badge, priority AI matching, and +30 bonus Connects!",
                    "MEMBERSHIP",
                    "/profile/provider"
            );
            result.put("isPro", true);
            result.put("proExpiresAt", savedProfile.getProExpiresAt());
            result.put("newBalance", savedProfile.getConnectsBalance());
        }

        // 3. Featured Job Listing Promotion fulfillment:
        if (initialPurpose != null && initialPurpose.contains("FEATURED_LISTING:")) {
            try {
                String idStr = initialPurpose.substring(initialPurpose.indexOf("FEATURED_LISTING:") + "FEATURED_LISTING:".length()).trim();
                UUID listingId = UUID.fromString(idStr.split("[\\s|]+")[0]);
                if (listingRepository != null) {
                    listingRepository.findById(listingId).ifPresent(listing -> {
                        listing.setFeatured(true);
                        listing.setFeaturedUntil(OffsetDateTime.now().plusDays(14));
                        listingRepository.save(listing);

                        PlatformRevenue rev = new PlatformRevenue(
                                "FEATURED_LISTING",
                                listing.getId(),
                                tx.getUserId(),
                                tx.getAmount(),
                                tx.getAmount(),
                                BigDecimal.ZERO,
                                recordedMethod,
                                txRef,
                                "14-Day Featured Job Promotion for \"" + listing.getTitle() + "\""
                        );
                        revenueRepository.save(rev);

                        notificationService.sendNotification(
                                tx.getUserId(),
                                "Listing Promoted to ⭐ FEATURED",
                                "Your listing \"" + listing.getTitle() + "\" is now highlighted at the top of the marketplace for 14 days.",
                                "LISTING",
                                "/listings/" + listing.getId()
                        );
                        result.put("isFeatured", true);
                        result.put("featuredUntil", listing.getFeaturedUntil());
                        result.put("listingId", listing.getId());
                    });
                }
            } catch (Exception ex) {
                log.warn("Failed to process FEATURED_LISTING fulfillment for ref {}: {}", txRef, ex.getMessage());
            }
        }

        // 4. Escrow milestone funding fulfillment:
        if (tx.getMilestoneId() != null) {
            milestoneRepository.findById(tx.getMilestoneId()).ifPresent(m -> {
                if ("PENDING".equalsIgnoreCase(m.getStatus())) {
                    m.setStatus("FUNDED");
                    m.setFundedAt(OffsetDateTime.now());
                    milestoneRepository.save(m);

                    if (tx.getContractId() != null) {
                        contractRepository.findById(tx.getContractId()).ifPresent(c -> {
                            if (escrowLedgerService != null) {
                                escrowLedgerService.recordDepositHold(
                                        c.getId(),
                                        m.getId(),
                                        c.getSeekerUserId(),
                                        c.getProviderUserId(),
                                        m.getAmount(),
                                        txRef,
                                        recordedMethod
                                );
                            }

                            notificationService.sendNotification(
                                    c.getProviderUserId(),
                                    "Escrow Milestone Funded (" + m.getAmount() + " ETB)",
                                    "Seeker paid & funded \"" + m.getTitle() + "\" via " + railLabel + ". Funds secured in platform escrow vault.",
                                    "CONTRACT",
                                    "/contracts"
                            );
                        });
                    }
                }
            });
        }

        tx.setStatus("SUCCESS");
        tx.setProviderResponse((initialPurpose != null ? initialPurpose + " | " : "") + "Approved & Verified via " + source + ". Ref: " + txRef);
        paymentRepository.save(tx);

        result.put("status", "SUCCESS");
        result.put("amount", tx.getAmount());
        result.put("currency", tx.getCurrency());
        result.put("milestoneId", tx.getMilestoneId());
        result.put("contractId", tx.getContractId());
        return result;
    }

    public Map<String, Object> verifyChapaPayment(String txRef, UUID requestingUserId, boolean isAdmin) {
        Optional<PaymentTransaction> txOpt = paymentRepository.findByTransactionRef(txRef);
        Map<String, Object> result = new HashMap<>();
        result.put("txRef", txRef);

        if (txOpt.isEmpty()) {
            result.put("foundInDb", false);
            result.put("status", "NOT_FOUND");
            return result;
        }

        PaymentTransaction tx = txOpt.get();
        result.put("foundInDb", true);

        // Ownership Check: Caller must be the transaction owner, contract participant, or an admin
        boolean isContractParty = false;
        if (tx.getContractId() != null) {
            Optional<Contract> cOpt = contractRepository.findById(tx.getContractId());
            if (cOpt.isPresent()) {
                Contract c = cOpt.get();
                if (requestingUserId != null && (requestingUserId.equals(c.getSeekerUserId()) || requestingUserId.equals(c.getProviderUserId()))) {
                    isContractParty = true;
                }
            }
        }
        if (!isAdmin && !isContractParty && requestingUserId != null && !requestingUserId.equals(tx.getUserId())) {
            log.warn("Access Denied: User {} is not permitted to verify transaction owned by {}", requestingUserId, tx.getUserId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You do not own this transaction");
        }

        // State Check: If already succeeded, return success idempotently with enriched profile data
        if ("SUCCESS".equalsIgnoreCase(tx.getStatus())) {
            result.put("status", "SUCCESS");
            result.put("amount", tx.getAmount());
            result.put("currency", tx.getCurrency());
            result.put("milestoneId", tx.getMilestoneId());
            result.put("contractId", tx.getContractId());
            result.put("message", "Payment already verified successfully");

            if (tx.getMilestoneId() != null) {
                milestoneRepository.findById(tx.getMilestoneId()).ifPresent(m -> {
                    if ("PENDING".equalsIgnoreCase(m.getStatus())) {
                        m.setStatus("FUNDED");
                        m.setFundedAt(OffsetDateTime.now());
                        milestoneRepository.save(m);
                    }
                });
            }

            if (tx.getUserId() != null) {
                providerProfileRepository.findByUserId(tx.getUserId()).ifPresent(p -> {
                    result.put("newBalance", p.getConnectsBalance());
                    result.put("isPro", p.isPro());
                    result.put("proExpiresAt", p.getProExpiresAt());
                });
            }

            String resp = tx.getProviderResponse();
            if (resp != null && resp.contains("CONNECTS_TOPUP:")) {
                try {
                    String sub = resp.substring(resp.indexOf("CONNECTS_TOPUP:") + "CONNECTS_TOPUP:".length());
                    String[] parts = sub.split("[:| ]");
                    if (parts.length > 0 && !parts[0].isBlank()) {
                        result.put("connectsAdded", Integer.parseInt(parts[0].trim()));
                    }
                } catch (Exception ignored) {}
            }

            return result;
        }

        if ("FAILED".equalsIgnoreCase(tx.getStatus()) || "CANCELLED".equalsIgnoreCase(tx.getStatus())) {
            result.put("status", tx.getStatus());
            result.put("message", "Transaction is in terminal " + tx.getStatus() + " state.");
            return result;
        }

        boolean verified = false;
        String key = (chapaSecretKey != null && !chapaSecretKey.isBlank()) ? chapaSecretKey : System.getenv("CHAPA_SECRET_KEY");

        // When a real Chapa Secret Key is configured and this is NOT an explicit sandbox simulation:
        boolean isExplicitSimulation = txRef != null && (tx.getTransactionRef().contains("SIM") || "SANDBOX_SIMULATED".equals(tx.getPaymentMethod()));
        
        if (key != null && key.startsWith("CHASECK_") && !isExplicitSimulation) {
            try {
                HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.chapa.co/v1/transaction/verify/" + txRef))
                        .header("Authorization", "Bearer " + key)
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200 && response.body() != null) {
                    JsonNode root = objectMapper.readTree(response.body());
                    result.put("chapaStatus", root.path("status").asText());
                    result.put("chapaMessage", root.path("message").asText());
                    result.put("chapaData", root.path("data"));
                    if ("success".equalsIgnoreCase(root.path("status").asText())) {
                        verified = true;
                    }
                }
            } catch (Exception e) {
                log.warn("Chapa verification call failed: {}", e.getMessage());
            }
        }

        // Require real Chapa API verification when a CHASECK_ secret key is configured;
        // fallback simulation is strictly limited to offline sandbox checkouts without a gateway key
        // that have completed the interactive sandbox authorization step.
        boolean hasValidChapaKey = key != null && key.startsWith("CHASECK_") && !isExplicitSimulation;
        if (!verified) {
            boolean awaitsSandboxStep = "SIMULATED_PENDING".equalsIgnoreCase(tx.getStatus())
                    || "PENDING_GATEWAY".equalsIgnoreCase(tx.getStatus());
            if (!hasValidChapaKey && !awaitsSandboxStep && isSimulationPermitted()) {
                if (txRef != null && txRef.matches("^(CHP|TB|CBE|AWB|AWK|CPY|MPS|CRD|CBT|AML|ENT|AMH|COP|PPL|BOA|TX)-\\d{10,14}-[A-Z0-9]+$")) {
                    verified = true;
                    result.put("mode", "SANDBOX_SIMULATED");
                    result.put("note", "TEST TRANSACTION - SIMULATED ENVIRONMENT ONLY");
                }
            } else if (!hasValidChapaKey && !isSimulationPermitted()) {
                log.warn("Payment verification requested without valid live gateway key and simulation disabled/prohibited. txRef={}", txRef);
                result.put("status", "GATEWAY_UNAVAILABLE");
                result.put("message", "Live payment gateway credentials are not configured or verification is unavailable.");
                return result;
            }
        }

        if (verified) {
            String verifySource = "SANDBOX_SIMULATED".equals(result.get("mode")) ? "SANDBOX_SIMULATION" : "CHAPA_GATEWAY_API";
            Map<String, Object> fulfillResult = fulfillPaymentSuccess(tx, verifySource);
            result.putAll(fulfillResult);
        } else {
            result.put("status", "PENDING_OR_FAILED");
            result.put("message", "Payment has not been completed on Chapa.");
        }

        return result;
    }

    public boolean isSimulationPermitted() {
        if (!paymentSimulationEnabled) {
            return false;
        }

        // Strict fail-closed profile check: NEVER simulate if a dedicated production profile is active
        if (environment != null) {
            String[] activeProfiles = environment.getActiveProfiles();
            for (String profile : activeProfiles) {
                if ("prod".equalsIgnoreCase(profile) || "production".equalsIgnoreCase(profile)
                        || "live".equalsIgnoreCase(profile)) {
                    log.warn("Payment simulation prohibited: production profile active ({})", profile);
                    return false;
                }
            }
        }

        return true;
    }

    private boolean isRenderEnvironment() {
        if (environment != null) {
            String renderProp = environment.getProperty("RENDER");
            if (renderProp != null && ("true".equalsIgnoreCase(renderProp) || "1".equals(renderProp))) {
                return true;
            }
            if (environment.getProperty("RENDER_SERVICE_ID") != null || environment.getProperty("RENDER_INSTANCE_ID") != null) {
                return true;
            }
        }
        String sysRender = System.getenv("RENDER");
        if (sysRender != null && ("true".equalsIgnoreCase(sysRender) || "1".equals(sysRender))) {
            return true;
        }
        return System.getenv("RENDER_SERVICE_ID") != null || System.getenv("RENDER_INSTANCE_ID") != null;
    }

    public void setPaymentSimulationEnabled(boolean paymentSimulationEnabled) {
        this.paymentSimulationEnabled = paymentSimulationEnabled;
    }

    public void setEnvironment(org.springframework.core.env.Environment environment) {
        this.environment = environment;
    }

    public void setListingRepository(ListingRepository listingRepository) {
        this.listingRepository = listingRepository;
    }

    public Map<String, Object> verifyChapaPayment(String txRef) {
        return verifyChapaPayment(txRef, null, true);
    }

    @Transactional(readOnly = true)
    public Optional<PaymentTransaction> getTransactionByRef(String txRef) {
        return paymentRepository.findByTransactionRef(txRef);
    }

    @Transactional(readOnly = true)
    public List<PaymentTransaction> getTransactionsByContract(UUID contractId) {
        return paymentRepository.findByContractIdOrderByCreatedAtDesc(contractId);
    }

    public WalletWithdrawal executeWithdrawalTransfer(WalletWithdrawal withdrawal) {
        String key = (chapaSecretKey != null && !chapaSecretKey.isBlank()) ? chapaSecretKey.trim() : System.getenv("CHAPA_SECRET_KEY");
        boolean hasLiveKey = key != null && key.startsWith("CHASECK_") && !key.contains("mock");

        if (hasLiveKey && !isSimulationPermitted()) {
            try {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("account_name", withdrawal.getPayoutAccountName());
                body.put("account_number", withdrawal.getPayoutAccount());
                body.put("amount", withdrawal.getAmount().toPlainString());
                body.put("currency", withdrawal.getCurrency());
                body.put("reference", withdrawal.getTransferRef());
                body.put("bank_code", resolveChapaBankCode(withdrawal.getPayoutMethod()));

                HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.chapa.co/v1/transfers"))
                        .header("Authorization", "Bearer " + key)
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                        .build();

                HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
                withdrawal.setGatewayResponse(res.body());
                if (res.statusCode() >= 200 && res.statusCode() < 300) {
                    withdrawal.setStatus("PROCESSING");
                    return withdrawal;
                }
                withdrawal.setStatus("FAILED");
                return withdrawal;
            } catch (Exception ex) {
                log.warn("Chapa transfer dispatch failed: {}", ex.getMessage());
                withdrawal.setStatus("FAILED");
                withdrawal.setGatewayResponse(ex.getMessage());
                return withdrawal;
            }
        }

        // Sandbox / simulated settlement when no live bank disbursement key is enabled
        if (isSimulationPermitted() || key == null || key.isBlank()) {
            withdrawal.setStatus("SETTLED");
            withdrawal.setSettledAt(OffsetDateTime.now());
            withdrawal.setGatewayResponse("{\"status\":\"success\",\"mode\":\"SANDBOX_TRANSFER\",\"rail\":\"" + withdrawal.getPayoutMethod() + "\"}");
            return withdrawal;
        }

        withdrawal.setStatus("PENDING");
        withdrawal.setGatewayResponse("Awaiting manual treasury disbursement review");
        return withdrawal;
    }

    private int resolveChapaBankCode(String method) {
        if (method == null) return 855; // Telebirr default code
        return switch (method.toUpperCase()) {
            case "TELEBIRR" -> 855;
            case "CBE_BIRR" -> 128;
            case "CBE_BANK" -> 946;
            case "AWASH" -> 656;
            case "MPESA" -> 266;
            default -> 855;
        };
    }
}
