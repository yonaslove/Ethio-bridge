package com.ethiobridge.service;

import com.ethiobridge.config.RateLimitFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class PlatformHardeningAndReceiptTest {

    @Test
    @DisplayName("ReceiptPdfService produces valid %PDF-1.4 bytes containing reference and ETB totals")
    void generatesValidPdfReceipt() {
        ReceiptPdfService svc = new ReceiptPdfService();
        byte[] pdf = svc.buildReceiptPdf(
                "Escrow Release Receipt",
                "PAYOUT-TEL-1234",
                "2026-12-07T00:00:00Z",
                "Dawit Tadesse",
                "provider1@ethiobridge.et",
                "TELEBIRR",
                "0911223344",
                "10000.00",
                "1000.00",
                "9000.00",
                "SETTLED",
                "Milestone completion"
        );

        String ascii = new String(pdf, StandardCharsets.ISO_8859_1);
        assertTrue(ascii.startsWith("%PDF-1.4"));
        assertTrue(ascii.contains("ETHIOBRIDGE OFFICIAL RECEIPT"));
        assertTrue(ascii.contains("PAYOUT-TEL-1234"));
        assertTrue(ascii.contains("9000.00 ETB"));
        assertTrue(ascii.endsWith("%%EOF"));
    }

    @Test
    @DisplayName("RateLimitFilter enforces sliding-window 429 limit on sensitive auth OTP endpoint")
    void enforcesRateLimitOnOtpEndpoint() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(new ObjectMapper(), true);

        for (int i = 0; i < 8; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/send-phone-otp");
            req.setRemoteAddr("197.156.80.10");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            assertEquals(200, res.getStatus(), "Request " + (i + 1) + " should pass");
        }

        // 9th request within same minute must be rate-limited with 429
        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/v1/auth/send-phone-otp");
        blockedReq.setRemoteAddr("197.156.80.10");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, new MockFilterChain());

        assertEquals(429, blockedRes.getStatus());
        assertTrue(blockedRes.getContentAsString().contains("RATE_LIMIT_EXCEEDED"));
    }
}
