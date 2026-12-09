package com.ethiobridge.service;

import com.ethiobridge.dto.ReviewDto;
import com.ethiobridge.entity.*;
import com.ethiobridge.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlatformUpgradesV2Test {

    @Test
    void fcmHttpV1BuildsModernMessageEnvelope() {
        DeviceTokenRepository repo = mock(DeviceTokenRepository.class);
        FcmPushService fcm = new FcmPushService(repo);
        assertFalse(fcm.isFcmConfigured());

        ReflectionTestUtils.setField(fcm, "fcmProjectId", "ethiobridge-prod");
        ReflectionTestUtils.setField(fcm, "serviceAccountJson", "{\"project_id\":\"ethiobridge-prod\"}");
        assertTrue(fcm.isFcmConfigured());

        Map<String, Object> v1 = fcm.buildHttpV1Message("fcm-token-123", "New Offer", "2500 ETB", Map.of("route", "/contracts"));
        @SuppressWarnings("unchecked")
        Map<String, Object> msg = (Map<String, Object>) v1.get("message");
        assertEquals("fcm-token-123", msg.get("token"));
        assertTrue(msg.containsKey("webpush"));
        assertTrue(msg.containsKey("android"));
    }

    @Test
    void smsServicePersistsOtpWhenRepositoryPresent() {
        SmsOtpChallengeRepository repo = mock(SmsOtpChallengeRepository.class);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SmsService sms = new SmsService();
        sms.setOtpRepository(repo);

        SmsService.OtpSendResult res = sms.sendOtp("0911223344", "LOGIN");
        assertEquals(6, res.code().length());
        verify(repo, times(1)).save(any(SmsOtpChallenge.class));

        SmsOtpChallenge stored = new SmsOtpChallenge("+251911223344", res.code(), "LOGIN", OffsetDateTime.now().plusMinutes(5));
        when(repo.findTopByPhoneNumberAndPurposeAndConsumedFalseOrderByCreatedAtDesc("+251911223344", "LOGIN"))
                .thenReturn(Optional.of(stored));

        assertTrue(sms.verifyOtp("+251911223344", res.code(), "LOGIN"));
        assertTrue(stored.isConsumed());
    }

    @Test
    void receiptPdfSupportsEthiopicUnicodeAndEthiopianCalendar() {
        ReceiptPdfService pdfService = new ReceiptPdfService();
        String ec = pdfService.toEthiopianCalendarString(LocalDate.of(2026, 9, 11));
        assertEquals("Meskerem 1, 2019 E.C.", ec);

        byte[] pdf = pdfService.buildReceiptPdf(
                "የክፍያ ደረሰኝ / Payment Receipt",
                "WDR-20261208-AA11BB",
                "2026-12-08",
                "ሳራ በቀለ (Sara Bekele)",
                "sara@ethiobridge.et",
                "TELEBIRR",
                "0911223344",
                "5000.00",
                "500.00",
                "4500.00",
                "SETTLED",
                "የፕሮጀክት ክፍያ ተፈጽሟል"
        );
        assertNotNull(pdf);
        assertTrue(pdf.length > 1000);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }

    @Test
    void objectStorageGeneratesPresignedUrlWhenConfigured() {
        ObjectStorageService storage = new ObjectStorageService();
        assertFalse(storage.isS3Enabled());
        assertNull(storage.generatePresignedGetUrl("file.zip", 300));

        ReflectionTestUtils.setField(storage, "storageProvider", "s3");
        ReflectionTestUtils.setField(storage, "endpoint", "https://r2.ethiobridge.example.com");
        ReflectionTestUtils.setField(storage, "bucket", "ethiobridge-deliverables");
        ReflectionTestUtils.setField(storage, "region", "auto");
        ReflectionTestUtils.setField(storage, "accessKey", "AKIAIOSFODNN7EXAMPLE");
        ReflectionTestUtils.setField(storage, "secretKey", "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY");

        assertTrue(storage.isS3Enabled());
        String presigned = storage.generatePresignedGetUrl("deliverable.zip", 300);
        assertNotNull(presigned);
        assertTrue(presigned.contains("X-Amz-Algorithm=AWS4-HMAC-SHA256"));
        assertTrue(presigned.contains("X-Amz-Signature="));
    }

    @Test
    void reviewServiceEnforcesCompletedContractAndTwoWayReviews() {
        ReviewRepository reviewRepo = mock(ReviewRepository.class);
        ListingRepository listingRepo = mock(ListingRepository.class);
        AppUserRepository userRepo = mock(AppUserRepository.class);
        ProviderProfileRepository providerRepo = mock(ProviderProfileRepository.class);
        ContractRepository contractRepo = mock(ContractRepository.class);
        ServiceBookingRepository bookingRepo = mock(ServiceBookingRepository.class);

        UUID seekerId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();
        UUID listingId = UUID.randomUUID();
        UUID contractId = UUID.randomUUID();

        Listing listing = new Listing();
        listing.setId(listingId);
        listing.setOwnerUserId(seekerId);

        when(listingRepo.findById(listingId)).thenReturn(Optional.of(listing));
        when(reviewRepo.findByListingIdAndReviewerUserId(listingId, seekerId)).thenReturn(Optional.empty());
        when(contractRepo.findUserContracts(seekerId)).thenReturn(List.of());
        when(bookingRepo.findUserBookings(seekerId)).thenReturn(List.of());

        ReviewService service = new ReviewService(reviewRepo, listingRepo, userRepo, providerRepo);
        service.setTransactionRepositories(contractRepo, bookingRepo);

        ReviewDto req = new ReviewDto();
        req.setRevieweeUserId(providerId);
        req.setRating(5);
        req.setComment("Great work");

        assertThrows(ResponseStatusException.class, () -> service.createReview(seekerId, listingId, req));

        Contract completed = new Contract(listingId, null, seekerId, providerId, "Build API", "Terms", java.math.BigDecimal.TEN);
        completed.setId(contractId);
        completed.setStatus("COMPLETED");
        when(contractRepo.findById(contractId)).thenReturn(Optional.of(completed));
        when(contractRepo.findUserContracts(providerId)).thenReturn(List.of(completed));
        when(reviewRepo.findByListingIdAndReviewerUserId(listingId, providerId)).thenReturn(Optional.empty());
        when(userRepo.findById(providerId)).thenReturn(Optional.of(new AppUser(UUID.randomUUID(), "p@test.et", "Dawit")));
        when(reviewRepo.save(any())).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        ReviewDto providerRatedSeeker = service.createContractReview(providerId, contractId, 5, "Prompt escrow release");
        assertEquals(seekerId, providerRatedSeeker.getRevieweeUserId());
        assertEquals(5, providerRatedSeeker.getRating());
    }

    @Test
    void translationAndTeamServicesWorkAcrossAllSupportedFlows() {
        TranslationService translation = new TranslationService();
        translation.setExternalTranslationEnabled(false);
        Map<String, Object> am = translation.translate("Thank you", "am");
        assertEquals("አመሰግናለሁ", am.get("translatedText"));
        Map<String, Object> om = translation.translate("Thank you", "om");
        assertEquals("Galatoomaa", om.get("translatedText"));
        Map<String, Object> howAreYou = translation.translate("how are you?", "am");
        assertEquals("እንዴት ነዎት?", howAreYou.get("translatedText"));
        String parsed = translation.parsePublicTranslateResponse("[[[\"ነገ እልክልዎታለሁ።\",\"I will send tomorrow.\",null,null,1]],null,\"en\"]");
        assertEquals("ነገ እልክልዎታለሁ።", parsed);
        assertEquals("አፈቅርሃለሁ፧", translation.parseChromeTranslateResponse("[[\"አፈቅርሃለሁ፧\",\"en\"]]"));
        assertEquals("ደህና ነኝ", translation.parseMyMemoryResponse("{\"responseStatus\":200,\"responseData\":{\"translatedText\":\"ደህና ነኝ\"}}"));

        EmployerTeamMemberRepository teamRepo = mock(EmployerTeamMemberRepository.class);
        AppUserRepository userRepo = mock(AppUserRepository.class);
        UUID ownerId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        AppUser owner = new AppUser(UUID.randomUUID(), "owner@company.et", "Sara Bekele");
        owner.setId(ownerId);
        AppUser member = new AppUser(UUID.randomUUID(), "hr@company.et", "Abebe");
        member.setId(memberId);

        when(userRepo.findById(ownerId)).thenReturn(Optional.of(owner));
        when(userRepo.findByEmail("hr@company.et")).thenReturn(Optional.of(member));
        when(teamRepo.findByOwnerUserIdAndMemberEmailIgnoreCase(ownerId, "hr@company.et")).thenReturn(Optional.empty());
        when(teamRepo.save(any())).thenAnswer(inv -> {
            EmployerTeamMember m = inv.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(m, "id", UUID.randomUUID());
            return m;
        });

        EmployerTeamService teamService = new EmployerTeamService(teamRepo, userRepo, null, null);
        Map<String, Object> invited = teamService.inviteMember(ownerId, "hr@company.et", "Abebe", "HIRING_MANAGER");
        assertEquals("INVITED", invited.get("status"));
        assertEquals("HIRING_MANAGER", invited.get("role"));
    }

    @Test
    void authServicePersistsSessionsAndResetTokensAcrossMemoryRestart() {
        AppUserRepository userRepo = mock(AppUserRepository.class);
        SeekerProfileRepository seekerRepo = mock(SeekerProfileRepository.class);
        ProviderProfileRepository providerRepo = mock(ProviderProfileRepository.class);
        SkillRepository skillRepo = mock(SkillRepository.class);
        ProviderSkillRepository providerSkillRepo = mock(ProviderSkillRepository.class);
        LocationRepository locRepo = mock(LocationRepository.class);
        org.springframework.security.crypto.password.PasswordEncoder encoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4);
        AuthSessionRepository sessionRepo = mock(AuthSessionRepository.class);
        PasswordResetTokenRepository resetRepo = mock(PasswordResetTokenRepository.class);

        UUID userId = UUID.randomUUID();
        AppUser user = new AppUser(UUID.randomUUID(), "persist@ethiobridge.et", "Yonas");
        user.setId(userId);
        user.setStatus("ACTIVE");
        user.setRoles(Set.of("SEEKER"));
        user.setPasswordHash(encoder.encode("Secret123"));

        when(userRepo.findByEmail("persist@ethiobridge.et")).thenReturn(Optional.of(user));
        when(userRepo.findById(userId)).thenReturn(Optional.of(user));
        when(sessionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(resetRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AuthService authService = new AuthService(userRepo, seekerRepo, providerRepo, skillRepo, providerSkillRepo, locRepo, encoder);
        authService.setSessionRepositories(sessionRepo, resetRepo);

        com.ethiobridge.dto.LoginRequest loginReq = new com.ethiobridge.dto.LoginRequest();
        loginReq.setEmailOrUsername("persist@ethiobridge.et");
        loginReq.setPassword("Secret123");

        com.ethiobridge.dto.AuthResponseDto loginRes = authService.login(loginReq);
        assertNotNull(loginRes.getToken());
        assertNotNull(loginRes.getRefreshToken());
        verify(sessionRepo, times(1)).save(any(AuthSession.class));

        // Simulate server restart: clear in-memory maps while DB still holds AuthSession
        @SuppressWarnings("unchecked")
        Map<String, ?> memSessions = (Map<String, ?>) ReflectionTestUtils.getField(AuthService.class, "ACTIVE_SESSIONS");
        @SuppressWarnings("unchecked")
        Map<String, ?> memRefresh = (Map<String, ?>) ReflectionTestUtils.getField(AuthService.class, "ACTIVE_REFRESH_TOKENS");
        memSessions.remove(loginRes.getToken());
        memRefresh.remove(loginRes.getRefreshToken());

        AuthSession persisted = new AuthSession(
                loginRes.getToken(),
                loginRes.getRefreshToken(),
                userId,
                "persist@ethiobridge.et",
                "SEEKER",
                OffsetDateTime.now().plusHours(24),
                OffsetDateTime.now().plusDays(7)
        );
        when(sessionRepo.findByAccessTokenAndRevokedFalse(loginRes.getToken())).thenReturn(Optional.of(persisted));
        when(sessionRepo.findByRefreshTokenAndRevokedFalse(loginRes.getRefreshToken())).thenReturn(Optional.of(persisted));

        assertNotNull(authService.getAuthenticationForToken(loginRes.getToken()), "Access token must resolve from DB after restart");

        memSessions.remove(loginRes.getToken());
        com.ethiobridge.dto.AuthResponseDto rotated = authService.refreshToken(loginRes.getRefreshToken());
        assertNotEquals(loginRes.getToken(), rotated.getToken());
        assertTrue(persisted.isRevoked(), "Old refresh session must be revoked in DB upon rotation");
    }
}
