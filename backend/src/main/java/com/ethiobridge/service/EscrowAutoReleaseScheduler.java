package com.ethiobridge.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically auto-releases delivered escrow milestones whose seeker inspection window has elapsed without revision or dispute.
 */
@Component
public class EscrowAutoReleaseScheduler {

    private static final Logger log = LoggerFactory.getLogger(EscrowAutoReleaseScheduler.class);
    private final ContractService contractService;

    public EscrowAutoReleaseScheduler(ContractService contractService) {
        this.contractService = contractService;
    }

    @Scheduled(fixedDelay = 300_000L, initialDelay = 60_000L)
    public void processAutoReleases() {
        try {
            int count = contractService.autoReleaseExpiredMilestones();
            if (count > 0) {
                log.info("Auto-released {} expired delivered escrow milestone(s)", count);
            }
        } catch (Exception ex) {
            log.warn("Escrow auto-release sweep encountered an issue: {}", ex.getMessage());
        }
    }
}
