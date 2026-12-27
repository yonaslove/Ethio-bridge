package com.ethiobridge.controller;

import com.ethiobridge.dto.ReviewDto;
import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.Contract;
import com.ethiobridge.entity.ContractMilestone;
import com.ethiobridge.entity.Dispute;
import com.ethiobridge.service.ContractService;
import com.ethiobridge.service.ReviewService;
import com.ethiobridge.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/contracts")
public class ContractController {

    private final ContractService contractService;
    private final UserService userService;
    private ReviewService reviewService;

    public ContractController(ContractService contractService, UserService userService) {
        this.contractService = contractService;
        this.userService = userService;
    }

    @Autowired(required = false)
    public void setReviewService(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getMyContracts(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(contractService.getUserContracts(user.getId()));
    }

    @PostMapping
    public ResponseEntity<Contract> createContract(@RequestBody Map<String, Object> body, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        UUID listingId = (body.get("listingId") != null && !body.get("listingId").toString().isBlank() && !"null".equalsIgnoreCase(body.get("listingId").toString()))
                ? UUID.fromString(body.get("listingId").toString()) : null;
        UUID applicationId = (body.get("applicationId") != null && !body.get("applicationId").toString().isBlank() && !"null".equalsIgnoreCase(body.get("applicationId").toString()))
                ? UUID.fromString(body.get("applicationId").toString()) : null;
        UUID providerUserId = UUID.fromString(body.get("providerUserId").toString());
        String title = (String) body.get("title");
        String terms = (String) body.getOrDefault("terms", "");
        BigDecimal totalAmount = new BigDecimal(body.get("totalAmount").toString());
        List<Map<String, Object>> milestones = (List<Map<String, Object>>) body.get("milestones");

        Contract contract = contractService.createContract(user.getId(), listingId, applicationId, providerUserId, title, terms, totalAmount, milestones);
        return ResponseEntity.ok(contract);
    }

    @PostMapping("/milestones/{milestoneId}/fund")
    public ResponseEntity<ContractMilestone> fundMilestone(@PathVariable UUID milestoneId,
                                                          @RequestBody Map<String, String> body,
                                                          Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String paymentMethod = body.getOrDefault("paymentMethod", "TELEBIRR");
        ContractMilestone milestone = contractService.fundMilestone(user.getId(), milestoneId, paymentMethod);
        return ResponseEntity.ok(milestone);
    }

    @PostMapping("/milestones/{milestoneId}/deliver")
    public ResponseEntity<ContractMilestone> deliverMilestone(@PathVariable UUID milestoneId,
                                                              @RequestBody(required = false) Map<String, String> body,
                                                              Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String deliveryNotes = body != null ? body.get("deliveryNotes") : null;
        ContractMilestone milestone = contractService.deliverMilestone(user.getId(), milestoneId, deliveryNotes);
        return ResponseEntity.ok(milestone);
    }

    @PostMapping("/milestones/{milestoneId}/revision")
    public ResponseEntity<ContractMilestone> requestRevision(@PathVariable UUID milestoneId,
                                                             @RequestBody Map<String, String> body,
                                                             Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String revisionReason = body.getOrDefault("revisionReason", "Additional changes requested");
        ContractMilestone milestone = contractService.requestMilestoneRevision(user.getId(), milestoneId, revisionReason);
        return ResponseEntity.ok(milestone);
    }

    @PostMapping("/milestones/{milestoneId}/release")
    public ResponseEntity<ContractMilestone> releaseMilestone(@PathVariable UUID milestoneId, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        ContractMilestone milestone = contractService.releaseMilestone(user.getId(), milestoneId);
        return ResponseEntity.ok(milestone);
    }

    @PostMapping("/{contractId}/dispute")
    public ResponseEntity<Dispute> raiseDispute(@PathVariable UUID contractId,
                                                @RequestBody Map<String, String> body,
                                                Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String reason = body.get("reason");
        String details = body.get("details");
        String evidenceFileUrls = body.get("evidenceFileUrls");
        Dispute dispute = contractService.raiseDispute(user.getId(), contractId, reason, details, evidenceFileUrls);
        return ResponseEntity.ok(dispute);
    }

    @PostMapping("/{contractId}/milestones/{milestoneId}/refund")
    public ResponseEntity<ContractMilestone> refundMilestone(@PathVariable UUID contractId,
                                                             @PathVariable UUID milestoneId,
                                                             @RequestBody(required = false) Map<String, String> body,
                                                             Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String reason = body != null ? body.get("reason") : "Direct milestone refund initiated";
        ContractMilestone milestone = contractService.refundMilestoneEscrow(contractId, milestoneId, user.getId(), reason);
        return ResponseEntity.ok(milestone);
    }

    @PostMapping("/{contractId}/review")
    public ResponseEntity<ReviewDto> reviewContractCounterparty(@PathVariable UUID contractId,
                                                                @RequestBody Map<String, Object> body,
                                                                Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        Integer rating = body.get("rating") != null ? Integer.parseInt(body.get("rating").toString()) : 5;
        String comment = body.get("comment") != null ? body.get("comment").toString() : "";
        return ResponseEntity.ok(reviewService.createContractReview(user.getId(), contractId, rating, comment));
    }

    @DeleteMapping("/{contractId}")
    public ResponseEntity<Void> deleteContract(@PathVariable UUID contractId, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        contractService.deletePendingContract(user.getId(), contractId);
        return ResponseEntity.noContent().build();
    }
}
