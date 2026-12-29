package com.ethiobridge.service;

import com.ethiobridge.dto.AuthResponseDto;
import com.ethiobridge.dto.LoginRequest;
import com.ethiobridge.dto.RegisterRequest;
import com.ethiobridge.dto.UserDto;
import com.ethiobridge.entity.*;
import com.ethiobridge.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Transactional
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AppUserRepository appUserRepository;
    private final SeekerProfileRepository seekerProfileRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final SkillRepository skillRepository;
    private final ProviderSkillRepository providerSkillRepository;
    private final LocationRepository locationRepository;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private final SmsService smsService;
    private final EmailService emailService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private AuthSessionRepository authSessionRepository;
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @org.springframework.beans.factory.annotation.Value("${app.google.client-id:}")
    private String googleClientId = "";

    @Autowired(required = false)
    public void setSessionRepositories(AuthSessionRepository authSessionRepository,
                                       PasswordResetTokenRepository passwordResetTokenRepository) {
        this.authSessionRepository = authSessionRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    // Token store with 24-hour TTL: token -> SessionDetails
    public record SessionDetails(String username, UUID userId, List<String> roles, long expiresAtMillis) {
        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }
    private static final long SESSION_TTL_MILLIS = 24 * 60 * 60 * 1000L; // 24 hours
    private static final Map<String, SessionDetails> ACTIVE_SESSIONS = new ConcurrentHashMap<>();

    // Refresh token store with 7-day TTL: refreshToken -> RefreshSessionDetails
    public record RefreshSessionDetails(UUID userId, String username, long expiresAtMillis) {
        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }
    private static final long REFRESH_TTL_MILLIS = 7 * 24 * 60 * 60 * 1000L; // 7 days
    private static final Map<String, RefreshSessionDetails> ACTIVE_REFRESH_TOKENS = new ConcurrentHashMap<>();

    // Password reset tokens with 15-minute TTL: resetToken -> ResetDetails
    public record ResetDetails(UUID userId, String email, long expiresAtMillis) {
        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }
    private static final long RESET_TTL_MILLIS = 15 * 60 * 1000L; // 15 mins
    private static final Map<String, ResetDetails> PASSWORD_RESET_TOKENS = new ConcurrentHashMap<>();

    public record RegistrationPhoneVerification(String normalizedPhone, long expiresAtMillis) {
        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMillis;
        }
    }
    private static final long REG_PHONE_TOKEN_TTL_MILLIS = 30 * 60 * 1000L; // 30 mins
    private static final Map<String, RegistrationPhoneVerification> REGISTRATION_PHONE_VERIFICATIONS = new ConcurrentHashMap<>();

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_TIME_MILLIS = 15 * 60 * 1000L; // 15 minutes
    private static final Map<String, FailedAttemptTracker> FAILED_ATTEMPTS = new ConcurrentHashMap<>();

    private record FailedAttemptTracker(int count, long lastAttemptTime) {}

    @Autowired
    public AuthService(AppUserRepository appUserRepository,
                       SeekerProfileRepository seekerProfileRepository,
                       ProviderProfileRepository providerProfileRepository,
                       SkillRepository skillRepository,
                       ProviderSkillRepository providerSkillRepository,
                       LocationRepository locationRepository,
                       org.springframework.security.crypto.password.PasswordEncoder passwordEncoder,
                       SmsService smsService,
                       EmailService emailService,
                       AuditLogService auditLogService,
                       @org.springframework.beans.factory.annotation.Autowired(required = false) NotificationService notificationService) {
        this.appUserRepository = appUserRepository;
        this.seekerProfileRepository = seekerProfileRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.skillRepository = skillRepository;
        this.providerSkillRepository = providerSkillRepository;
        this.locationRepository = locationRepository;
        this.passwordEncoder = passwordEncoder;
        this.smsService = smsService;
        this.emailService = emailService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public AuthService(AppUserRepository appUserRepository,
                       SeekerProfileRepository seekerProfileRepository,
                       ProviderProfileRepository providerProfileRepository,
                       SkillRepository skillRepository,
                       ProviderSkillRepository providerSkillRepository,
                       LocationRepository locationRepository,
                       org.springframework.security.crypto.password.PasswordEncoder passwordEncoder,
                       SmsService smsService,
                       EmailService emailService,
                       AuditLogService auditLogService) {
        this(appUserRepository, seekerProfileRepository, providerProfileRepository, skillRepository,
                providerSkillRepository, locationRepository, passwordEncoder, smsService, emailService, auditLogService, null);
    }

    public AuthService(AppUserRepository appUserRepository,
                       SeekerProfileRepository seekerProfileRepository,
                       ProviderProfileRepository providerProfileRepository,
                       SkillRepository skillRepository,
                       ProviderSkillRepository providerSkillRepository,
                       LocationRepository locationRepository,
                       org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        this(appUserRepository, seekerProfileRepository, providerProfileRepository, skillRepository,
                providerSkillRepository, locationRepository, passwordEncoder, null, null, null, null);
    }

    public AuthResponseDto login(LoginRequest req) {
        evictExpiredMemoryStores();

        String input = req.getEmailOrUsername().trim().toLowerCase();
        String pass = req.getPassword();

        // Check if demo user identifier was passed
        String email = input.contains("@") ? input : input + "@ethiobridge.et";

        // Check login rate limiting
        FailedAttemptTracker tracker = FAILED_ATTEMPTS.get(email);
        if (tracker != null && tracker.count() >= MAX_FAILED_ATTEMPTS) {
            long elapsed = System.currentTimeMillis() - tracker.lastAttemptTime();
            if (elapsed < LOCK_TIME_MILLIS) {
                long remainingMinutes = (LOCK_TIME_MILLIS - elapsed) / 60000 + 1;
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many failed login attempts. Account temporarily locked for " + remainingMinutes + " minute(s).");
            } else {
                FAILED_ATTEMPTS.remove(email);
            }
        }

        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(() -> {
                    recordFailedAttempt(email, tracker);
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
                });

        if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account has been suspended");
        }

        if (user.getPasswordHash() == null || !passwordEncoder.matches(pass, user.getPasswordHash())) {
            recordFailedAttempt(email, tracker);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        // Login success - reset failed attempts
        FAILED_ATTEMPTS.remove(email);

        List<String> roles = resolveRoles(user);
        TokenPair pair = issueAndPersistSession(user, roles);

        if (auditLogService != null) {
            auditLogService.log(user.getId(), "USER_LOGIN", "AppUser", user.getId().toString(), "User logged in successfully", null);
        }

        UserDto userDto = new UserDto(
                user.getId(),
                user.getKeycloakSubject(),
                user.getEmail(),
                user.getFullName(),
                roles,
                user.getStatus(),
                user.getPhoneNumber(),
                user.isVerified(),
                user.isPhoneVerified()
        );

        return new AuthResponseDto(pair.accessToken(), pair.refreshToken(), SESSION_TTL_MILLIS / 1000L, userDto, roles);
    }

    public String getGoogleClientId() {
        return googleClientId != null ? googleClientId.trim() : "";
    }

    public record GoogleUserInfo(String email, String fullName, String subject) {}

    public AuthResponseDto loginWithGoogle(String idToken, String accessToken, String requestedRole) {
        evictExpiredMemoryStores();
        GoogleUserInfo info = verifyGoogleCredentials(idToken, accessToken);
        if (info == null || info.email() == null || info.email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Could not verify Google account email");
        }

        String email = info.email().trim().toLowerCase();
        AppUser user = appUserRepository.findByEmail(email).orElse(null);

        if (user == null) {
            String role = (requestedRole != null && !requestedRole.isBlank()) ? requestedRole.trim().toUpperCase() : "SEEKER";
            if (!role.equals("SEEKER") && !role.equals("PROVIDER") && !role.equals("DUAL")) {
                role = "SEEKER";
            }
            user = new AppUser(UUID.randomUUID(), email,
                    (info.fullName() != null && !info.fullName().isBlank()) ? info.fullName().trim() : email.split("@")[0]);
            user.setStatus("ACTIVE");
            user.setEmailVerified(true);

            Set<String> assignedRoles = new HashSet<>();
            if ("DUAL".equals(role)) {
                assignedRoles.add("SEEKER");
                assignedRoles.add("PROVIDER");
            } else {
                assignedRoles.add(role);
            }
            user.setRoles(assignedRoles);
            user = appUserRepository.saveAndFlush(user);

            Location defaultLoc = locationRepository.findById(1L).orElse(null);
            if ("SEEKER".equals(role) || "DUAL".equals(role)) {
                SeekerProfile sp = new SeekerProfile();
                sp.setUserId(user.getId());
                sp.setHeadline("Talent Seeker");
                sp.setBio("Joined via Google Sign-In.");
                sp.setLocation(defaultLoc);
                seekerProfileRepository.save(sp);
            }
            if ("PROVIDER".equals(role) || "DUAL".equals(role)) {
                ProviderProfile pp = new ProviderProfile();
                pp.setUserId(user.getId());
                pp.setHeadline("Professional Provider");
                pp.setBio("Joined via Google Sign-In.");
                pp.setLocation(defaultLoc);
                pp.setAvailability("FULL_TIME");
                pp.setHourlyRate(new BigDecimal("450.00"));
                pp.setYearsExperience(1);
                pp.setCategoryFocus("ANY");
                providerProfileRepository.save(pp);
            }
        }

        if ("SUSPENDED".equalsIgnoreCase(user.getStatus()) || "DEACTIVATED".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is not active");
        }

        List<String> roles = resolveRoles(user);
        TokenPair pair = issueAndPersistSession(user, roles);

        if (auditLogService != null) {
            auditLogService.log(user.getId(), "USER_LOGIN_GOOGLE", "AppUser", user.getId().toString(), "Signed in with Google", null);
        }

        UserDto userDto = new UserDto(
                user.getId(), user.getKeycloakSubject(), user.getEmail(), user.getFullName(),
                roles, user.getStatus(), user.getPhoneNumber(), user.isVerified(), user.isPhoneVerified()
        );
        return new AuthResponseDto(pair.accessToken(), pair.refreshToken(), SESSION_TTL_MILLIS / 1000L, userDto, roles);
    }

    protected GoogleUserInfo verifyGoogleCredentials(String idToken, String accessToken) {
        try {
            java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder()
                    .connectTimeout(java.time.Duration.ofSeconds(5))
                    .build();
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();

            if (idToken != null && !idToken.isBlank()) {
                String url = "https://oauth2.googleapis.com/tokeninfo?id_token="
                        + java.net.URLEncoder.encode(idToken.trim(), java.nio.charset.StandardCharsets.UTF_8);
                java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(url))
                        .timeout(java.time.Duration.ofSeconds(10))
                        .GET()
                        .build();
                java.net.http.HttpResponse<String> res = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Google ID token");
                }
                Map<?, ?> data = mapper.readValue(res.body(), Map.class);
                String configuredClientId = getGoogleClientId();
                if (!configuredClientId.isEmpty() && !configuredClientId.equals(String.valueOf(data.get("aud")))) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google token audience mismatch");
                }
                Object emailVerified = data.get("email_verified");
                if (emailVerified != null && !"true".equalsIgnoreCase(String.valueOf(emailVerified))) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google email is not verified");
                }
                return new GoogleUserInfo(
                        String.valueOf(data.get("email")),
                        data.get("name") != null ? String.valueOf(data.get("name")) : null,
                        data.get("sub") != null ? String.valueOf(data.get("sub")) : null
                );
            }

            if (accessToken != null && !accessToken.isBlank()) {
                java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create("https://www.googleapis.com/oauth2/v3/userinfo"))
                        .header("Authorization", "Bearer " + accessToken.trim())
                        .timeout(java.time.Duration.ofSeconds(10))
                        .GET()
                        .build();
                java.net.http.HttpResponse<String> res = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Google access token");
                }
                Map<?, ?> data = mapper.readValue(res.body(), Map.class);
                return new GoogleUserInfo(
                        String.valueOf(data.get("email")),
                        data.get("name") != null ? String.valueOf(data.get("name")) : null,
                        data.get("sub") != null ? String.valueOf(data.get("sub")) : null
                );
            }

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Google idToken or accessToken is required");
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Failed to verify Google credentials");
        }
    }

    public AuthResponseDto refreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refresh token is required");
        }

        String cleanRefresh = refreshToken.trim();
        UUID resolvedUserId = null;

        RefreshSessionDetails refreshSession = ACTIVE_REFRESH_TOKENS.get(cleanRefresh);
        if (refreshSession != null) {
            if (refreshSession.isExpired()) {
                ACTIVE_REFRESH_TOKENS.remove(cleanRefresh);
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired. Please sign in again.");
            }
            resolvedUserId = refreshSession.userId();
            ACTIVE_REFRESH_TOKENS.remove(cleanRefresh);
        } else if (authSessionRepository != null) {
            AuthSession dbSession = authSessionRepository.findByRefreshTokenAndRevokedFalse(cleanRefresh).orElse(null);
            if (dbSession == null || OffsetDateTime.now().isAfter(dbSession.getRefreshExpiresAt())) {
                if (dbSession != null) {
                    dbSession.setRevoked(true);
                    authSessionRepository.save(dbSession);
                }
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired. Please sign in again.");
            }
            resolvedUserId = dbSession.getUserId();
            ACTIVE_SESSIONS.remove(dbSession.getAccessToken());
            dbSession.setRevoked(true);
            authSessionRepository.save(dbSession);
        } else {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired. Please sign in again.");
        }

        AppUser user = appUserRepository.findById(resolvedUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found"));

        if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account has been suspended");
        }

        // Token rotation: issue & persist fresh session pair
        List<String> roles = resolveRoles(user);
        TokenPair pair = issueAndPersistSession(user, roles);

        UserDto userDto = new UserDto(
                user.getId(),
                user.getKeycloakSubject(),
                user.getEmail(),
                user.getFullName(),
                roles,
                user.getStatus(),
                user.getPhoneNumber(),
                user.isVerified(),
                user.isPhoneVerified()
        );

        return new AuthResponseDto(pair.accessToken(), pair.refreshToken(), SESSION_TTL_MILLIS / 1000L, userDto, roles);
    }

    private record TokenPair(String accessToken, String refreshToken) {}

    private TokenPair issueAndPersistSession(AppUser user, List<String> roles) {
        String token = "eb-" + UUID.randomUUID();
        String refreshToken = "eb-ref-" + UUID.randomUUID();
        long nowMs = System.currentTimeMillis();
        ACTIVE_SESSIONS.put(token, new SessionDetails(user.getEmail(), user.getId(), roles, nowMs + SESSION_TTL_MILLIS));
        ACTIVE_REFRESH_TOKENS.put(refreshToken, new RefreshSessionDetails(user.getId(), user.getEmail(), nowMs + REFRESH_TTL_MILLIS));

        if (authSessionRepository != null) {
            OffsetDateTime now = OffsetDateTime.now();
            AuthSession dbSession = new AuthSession(
                    token,
                    refreshToken,
                    user.getId(),
                    user.getEmail(),
                    String.join(",", roles),
                    now.plusSeconds(SESSION_TTL_MILLIS / 1000L),
                    now.plusSeconds(REFRESH_TTL_MILLIS / 1000L)
            );
            authSessionRepository.save(dbSession);
        }
        return new TokenPair(token, refreshToken);
    }

    private void recordFailedAttempt(String email, FailedAttemptTracker tracker) {
        int newCount = (tracker == null ? 0 : tracker.count()) + 1;
        FAILED_ATTEMPTS.put(email, new FailedAttemptTracker(newCount, System.currentTimeMillis()));
    }

    public void validatePasswordPolicy(String password) {
        if (password == null || password.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters long");
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);

        if (!hasUpper || !hasLower || !hasDigit) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must contain at least one uppercase letter, one lowercase letter, and one number");
        }
    }

    public AuthResponseDto register(RegisterRequest req) {
        evictExpiredMemoryStores();

        String email = req.getEmail().trim().toLowerCase();
        if (appUserRepository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A user with this email address already exists");
        }

        validatePasswordPolicy(req.getPassword());

        String role = req.getRole().toUpperCase();
        if (!role.equals("SEEKER") && !role.equals("PROVIDER") && !role.equals("DUAL")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role must be SEEKER, PROVIDER, or DUAL");
        }

        AppUser user = new AppUser(UUID.randomUUID(), email, req.getFullName().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setStatus("ACTIVE");

        Set<String> assignedRoles = new HashSet<>();
        if ("DUAL".equals(role)) {
            assignedRoles.add("SEEKER");
            assignedRoles.add("PROVIDER");
        } else {
            assignedRoles.add(role);
        }
        user.setRoles(assignedRoles);

        if (req.getPhoneNumber() != null && !req.getPhoneNumber().isBlank()) {
            String rawPhone = req.getPhoneNumber().trim();
            String normalizedPhone = (smsService != null && smsService.isValidEthiopianPhone(rawPhone))
                    ? smsService.normalizeEthiopianPhone(rawPhone)
                    : rawPhone;
            user.setPhoneNumber(normalizedPhone);

            if (req.getPhoneVerificationToken() != null && !req.getPhoneVerificationToken().isBlank()) {
                String regToken = req.getPhoneVerificationToken().trim();
                RegistrationPhoneVerification verification = REGISTRATION_PHONE_VERIFICATIONS.remove(regToken);
                if (verification == null || verification.isExpired()
                        || !verification.normalizedPhone().equals(normalizedPhone)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Phone verification token is invalid or expired. Please verify your phone number again.");
                }
                user.setPhoneVerified(true);
            } else if (req.getPhoneOtpCode() != null && !req.getPhoneOtpCode().isBlank()) {
                if (smsService == null || !smsService.isValidEthiopianPhone(normalizedPhone)
                        || !smsService.verifyOtp(normalizedPhone, req.getPhoneOtpCode(), "REGISTER")) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired phone OTP code");
                }
                user.setPhoneVerified(true);
            }
        }

        user = appUserRepository.saveAndFlush(user);

        Location location = null;
        if (req.getCustomLocation() != null && !req.getCustomLocation().isBlank()) {
            String customName = req.getCustomLocation().trim();
            location = locationRepository.findFirstByNameIgnoreCase(customName)
                    .orElseGet(() -> {
                        Location loc = new Location();
                        loc.setName(customName);
                        loc.setRegion("Ethiopia (Custom / User Address)");
                        loc.setCountry("ET");
                        loc.setLatitude(req.getLatitude() != null ? req.getLatitude() : 9.0054);
                        loc.setLongitude(req.getLongitude() != null ? req.getLongitude() : 38.7636);
                        return locationRepository.save(loc);
                    });
            if (req.getLatitude() != null && req.getLongitude() != null) {
                location.setLatitude(req.getLatitude());
                location.setLongitude(req.getLongitude());
                locationRepository.save(location);
            }
        } else if (req.getLocationId() != null) {
            location = locationRepository.findById(req.getLocationId()).orElse(null);
        } else {
            location = locationRepository.findById(1L).orElse(null);
        }

        if ("SEEKER".equals(role) || "DUAL".equals(role)) {
            SeekerProfile sp = new SeekerProfile();
            sp.setUserId(user.getId());
            sp.setHeadline(req.getHeadline() != null ? req.getHeadline() : "Talent Seeker");
            sp.setBio(req.getBio() != null ? req.getBio() : "Looking for professional talent across Ethiopia.");
            sp.setLocation(location);
            seekerProfileRepository.save(sp);
        }

        if ("PROVIDER".equals(role) || "DUAL".equals(role)) {
            ProviderProfile pp = new ProviderProfile();
            pp.setUserId(user.getId());
            pp.setHeadline(req.getHeadline() != null ? req.getHeadline() : "Verified Professional");
            pp.setBio(req.getBio() != null ? req.getBio() : "Experienced service provider.");
            pp.setLocation(location);
            pp.setAvailability(req.getAvailability() != null ? req.getAvailability() : "FULL_TIME");
            pp.setHourlyRate(req.getHourlyRate() != null ? req.getHourlyRate() : new BigDecimal("450.00"));
            pp.setYearsExperience(req.getYearsExperience() != null ? req.getYearsExperience() : 2);
            pp.setCategoryFocus("ANY");
            pp.setAvatarUrl(req.getAvatarUrl());
            pp.setPortfolioUrl(req.getPortfolioUrl());
            pp.setEducation(req.getEducation());
            pp.setLanguages(req.getLanguages());

            StringBuilder profileText = new StringBuilder();
            if (req.getHeadline() != null) profileText.append(req.getHeadline()).append(". ");
            if (req.getBio() != null) profileText.append(req.getBio()).append(" ");
            if (req.getEducation() != null) profileText.append("Education: ").append(req.getEducation()).append(". ");
            if (req.getLanguages() != null) profileText.append("Languages: ").append(req.getLanguages()).append(". ");
            if (req.getPortfolioUrl() != null) profileText.append("Portfolio: ").append(req.getPortfolioUrl()).append(". ");
            pp.setProfileText(profileText.toString().trim());

            pp = providerProfileRepository.save(pp);

            if (req.getInitialSkillIds() != null && !req.getInitialSkillIds().isEmpty()) {
                Set<Long> uniqueSkillIds = new LinkedHashSet<>(req.getInitialSkillIds());
                for (Long sId : uniqueSkillIds) {
                    Optional<Skill> sk = skillRepository.findById(sId);
                    if (sk.isPresent()) {
                        ProviderSkill ps = new ProviderSkill(pp, sk.get(), 4, new BigDecimal("3.0"));
                        providerSkillRepository.save(ps);
                    }
                }
            }

            // Custom user-defined skills added via 'Other'
            if (req.getCustomSkills() != null && !req.getCustomSkills().isEmpty()) {
                for (String cSkill : req.getCustomSkills()) {
                    if (cSkill != null && !cSkill.isBlank()) {
                        String sName = cSkill.trim();
                        Skill sk = skillRepository.findFirstByNameIgnoreCase(sName)
                                .orElseGet(() -> {
                                    Skill newSk = new Skill();
                                    newSk.setName(sName);
                                    newSk.setSlug(sName.toLowerCase().replaceAll("[^a-z0-9]+", "-"));
                                    newSk.setCategory(com.ethiobridge.model.SkillCategory.OTHER);
                                    newSk.setActive(true);
                                    return skillRepository.save(newSk);
                                });
                        ProviderSkill ps = new ProviderSkill(pp, sk, 4, new BigDecimal("3.0"));
                        providerSkillRepository.save(ps);
                    }
                }
            }
        }

        List<String> roles = resolveRoles(user);
        TokenPair pair = issueAndPersistSession(user, roles);
        String token = pair.accessToken();
        String refreshToken = pair.refreshToken();

        if (emailService != null) {
            try {
                emailService.sendWelcomeEmail(user.getEmail(), user.getFullName());
            } catch (Exception ex) {
                log.warn("Failed to dispatch welcome email: {}", ex.getMessage());
            }
        }

        if (auditLogService != null) {
            try {
                auditLogService.log(user.getId(), "USER_REGISTER", "AppUser", user.getId().toString(), "Registered as " + role, null);
            } catch (Exception ex) {
                log.warn("Failed to log registration event: {}", ex.getMessage());
            }
        }

        UserDto userDto = new UserDto(
                user.getId(),
                user.getKeycloakSubject(),
                user.getEmail(),
                user.getFullName(),
                roles,
                user.getStatus(),
                user.getPhoneNumber(),
                user.isVerified(),
                user.isPhoneVerified()
        );

        return new AuthResponseDto(token, refreshToken, SESSION_TTL_MILLIS / 1000L, userDto, roles);
    }

    public void sendPasswordReset(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email or phone identifier is required");
        }

        String input = identifier.trim().toLowerCase();
        AppUser user = null;

        if (input.contains("@")) {
            user = appUserRepository.findByEmail(input).orElse(null);
        } else {
            String norm = smsService != null ? smsService.normalizeEthiopianPhone(input) : input;
            user = appUserRepository.findAll().stream()
                    .filter(u -> u.getPhoneNumber() != null && u.getPhoneNumber().replaceAll("[^0-9]", "").endsWith(norm.replaceAll("[^0-9]", "")))
                    .findFirst().orElse(null);
        }

        // Even if user not found, don't leak account existence to callers (prevent user enumeration)
        if (user == null) {
            log.info("Password reset requested for non-existent user identifier: {}", identifier);
            return;
        }

        String resetToken = String.format("%06d", new java.security.SecureRandom().nextInt(1_000_000));
        PASSWORD_RESET_TOKENS.put(resetToken, new ResetDetails(user.getId(), user.getEmail(), System.currentTimeMillis() + RESET_TTL_MILLIS));
        if (passwordResetTokenRepository != null) {
            passwordResetTokenRepository.save(new PasswordResetToken(
                    resetToken, user.getId(), user.getEmail(), OffsetDateTime.now().plusSeconds(RESET_TTL_MILLIS / 1000L)
            ));
        }

        if (user.getEmail() != null && emailService != null) {
            emailService.sendPasswordResetCodeEmail(user.getEmail(), user.getFullName(), resetToken);
        }

        if (user.getPhoneNumber() != null && smsService != null) {
            smsService.sendVerificationOtp(user.getPhoneNumber());
        }
    }

    public void resetPassword(String resetToken, String newPassword) {
        if (resetToken == null || resetToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reset token is required");
        }

        String trimmedToken = resetToken.trim();
        UUID resetUserId = null;
        ResetDetails details = PASSWORD_RESET_TOKENS.get(trimmedToken);
        if (details != null) {
            if (details.isExpired()) {
                PASSWORD_RESET_TOKENS.remove(trimmedToken);
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password reset token is invalid or has expired");
            }
            resetUserId = details.userId();
        } else if (passwordResetTokenRepository != null) {
            PasswordResetToken dbToken = passwordResetTokenRepository.findByTokenAndUsedFalse(trimmedToken).orElse(null);
            if (dbToken == null || OffsetDateTime.now().isAfter(dbToken.getExpiresAt())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password reset token is invalid or has expired");
            }
            resetUserId = dbToken.getUserId();
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password reset token is invalid or has expired");
        }

        validatePasswordPolicy(newPassword);

        AppUser user = appUserRepository.findById(resetUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        appUserRepository.save(user);

        // Security: Invalidate reset token and revoke all existing sessions to force re-authentication
        PASSWORD_RESET_TOKENS.remove(trimmedToken);
        if (passwordResetTokenRepository != null) {
            passwordResetTokenRepository.findByTokenAndUsedFalse(trimmedToken).ifPresent(t -> {
                t.setUsed(true);
                passwordResetTokenRepository.save(t);
            });
        }
        revokeAllUserSessions(user.getId(), null);

        if (auditLogService != null) {
            auditLogService.log(user.getId(), "RESET_PASSWORD", "AppUser", user.getId().toString(), "Password reset successfully completed", null);
        }
    }

    public SmsService.OtpSendResult sendRegistrationPhoneOtp(String phoneNumber) {
        if (smsService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SMS service unavailable");
        }
        String normalized = smsService.normalizeEthiopianPhone(phoneNumber);
        if (normalized == null || !smsService.isValidEthiopianPhone(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid Ethiopian phone number (09... or 07...)");
        }
        return smsService.sendOtp(normalized, "REGISTER");
    }

    public String verifyRegistrationPhoneOtp(String phoneNumber, String code) {
        if (smsService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SMS service unavailable");
        }
        String normalized = smsService.normalizeEthiopianPhone(phoneNumber);
        if (normalized == null || !smsService.isValidEthiopianPhone(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid Ethiopian phone number (09... or 07...)");
        }
        if (code == null || code.isBlank() || !smsService.verifyOtp(normalized, code, "REGISTER")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP code");
        }
        String verificationToken = "eb-reg-phone-" + UUID.randomUUID();
        REGISTRATION_PHONE_VERIFICATIONS.put(
                verificationToken,
                new RegistrationPhoneVerification(normalized, System.currentTimeMillis() + REG_PHONE_TOKEN_TTL_MILLIS)
        );
        return verificationToken;
    }

    private static final java.util.concurrent.ConcurrentHashMap<String, EmailOtpRecord> REGISTRATION_EMAIL_OTPS =
            new java.util.concurrent.ConcurrentHashMap<>();

    private record EmailOtpRecord(String code, long expiresAtMillis) {}

    public void sendRegistrationEmailOtp(String email) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email address");
        }
        String normalized = email.trim().toLowerCase(java.util.Locale.ROOT);
        if (appUserRepository.findByEmail(normalized).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        String code = String.format("%06d", new java.security.SecureRandom().nextInt(1_000_000));
        REGISTRATION_EMAIL_OTPS.put(normalized, new EmailOtpRecord(code, System.currentTimeMillis() + 15 * 60_000L));
        if (emailService != null) {
            emailService.sendRegistrationVerificationEmail(normalized, code);
        }
    }

    public String verifyRegistrationEmailOtp(String email, String code) {
        if (email == null || email.isBlank() || code == null || code.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email and verification code are required");
        }
        String normalized = email.trim().toLowerCase(java.util.Locale.ROOT);
        EmailOtpRecord record = REGISTRATION_EMAIL_OTPS.get(normalized);
        if (record == null || System.currentTimeMillis() > record.expiresAtMillis() || !record.code().equals(code.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired email verification code");
        }
        REGISTRATION_EMAIL_OTPS.remove(normalized);
        return "eb-reg-email-" + UUID.randomUUID();
    }

    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be at least 6 characters");
        }
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getPasswordHash() != null && !user.getPasswordHash().isBlank()) {
            if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
            }
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        appUserRepository.save(user);
    }

    public SmsService.OtpSendResult sendPhoneVerification(UUID userId, String phoneNumber) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (smsService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SMS service unavailable");
        }

        SmsService.OtpSendResult res = smsService.sendVerificationOtp(phoneNumber);

        if (notificationService != null) {
            notificationService.sendNotification(
                    userId,
                    "Ethio Telecom / Safaricom SMS OTP",
                    "Your phone verification security code is " + res.code() + ". Valid for 5 minutes.",
                    "SYSTEM",
                    "/verification"
            );
        }

        return res;
    }

    public boolean verifyPhoneCode(UUID userId, String phoneNumber, String code) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (smsService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SMS service unavailable");
        }

        boolean ok = smsService.verifyOtp(phoneNumber, code);
        if (ok) {
            user.setPhoneVerified(true);
            user.setPhoneNumber(smsService.normalizeEthiopianPhone(phoneNumber));
            appUserRepository.save(user);

            if (auditLogService != null) {
                auditLogService.log(userId, "VERIFY_PHONE", "AppUser", userId.toString(), "Phone verified: " + user.getPhoneNumber(), null);
            }
        }
        return ok;
    }

    public SmsService.OtpSendResult sendLoginPhoneOtp(String phoneNumber) {
        if (smsService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SMS service unavailable");
        }
        String normalized = smsService.normalizeEthiopianPhone(phoneNumber);
        if (normalized == null || !smsService.isValidEthiopianPhone(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid Ethiopian phone number (09... or 07...)");
        }
        appUserRepository.findByPhoneNumber(normalized)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No registered account uses this phone number"));
        return smsService.sendOtp(normalized, "LOGIN");
    }

    public AuthResponseDto loginWithPhoneOtp(String phoneNumber, String code) {
        if (smsService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SMS service unavailable");
        }
        String normalized = smsService.normalizeEthiopianPhone(phoneNumber);
        if (normalized == null || !smsService.isValidEthiopianPhone(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Ethiopian phone number");
        }
        AppUser user = appUserRepository.findByPhoneNumber(normalized)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found for this phone number"));
        if ("SUSPENDED".equalsIgnoreCase(user.getStatus()) || "DEACTIVATED".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is not active");
        }
        if (!smsService.verifyOtp(normalized, code, "LOGIN")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired SMS OTP code");
        }
        if (!user.isPhoneVerified()) {
            user.setPhoneVerified(true);
            appUserRepository.save(user);
        }

        List<String> roles = resolveRoles(user);
        TokenPair pair = issueAndPersistSession(user, roles);

        if (auditLogService != null) {
            auditLogService.log(user.getId(), "USER_LOGIN_OTP", "AppUser", user.getId().toString(), "Passwordless SMS OTP sign-in", null);
        }

        UserDto userDto = new UserDto(
                user.getId(), user.getKeycloakSubject(), user.getEmail(), user.getFullName(),
                roles, user.getStatus(), user.getPhoneNumber(), user.isVerified(), user.isPhoneVerified()
        );
        return new AuthResponseDto(pair.accessToken(), pair.refreshToken(), SESSION_TTL_MILLIS / 1000L, userDto, roles);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getUserActiveSessions(UUID userId, String currentToken) {
        evictExpiredMemoryStores();
        String cleanCurrent = currentToken != null && currentToken.startsWith("Bearer ")
                ? currentToken.substring(7).trim() : (currentToken != null ? currentToken.trim() : "");

        if (authSessionRepository != null) {
            OffsetDateTime now = OffsetDateTime.now();
            return authSessionRepository.findByUserIdAndRevokedFalse(userId).stream()
                    .filter(s -> s.getExpiresAt().isAfter(now))
                    .map(s -> {
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("tokenPrefix", s.getAccessToken().substring(0, Math.min(12, s.getAccessToken().length())) + "...");
                        row.put("current", s.getAccessToken().equals(cleanCurrent));
                        row.put("expiresAt", s.getExpiresAt().toString());
                        row.put("roles", Arrays.asList(s.getRolesCsv().split(",")));
                        return row;
                    })
                    .toList();
        }

        return ACTIVE_SESSIONS.entrySet().stream()
                .filter(e -> e.getValue().userId().equals(userId) && !e.getValue().isExpired())
                .map(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("tokenPrefix", e.getKey().substring(0, Math.min(12, e.getKey().length())) + "...");
                    row.put("current", e.getKey().equals(cleanCurrent));
                    row.put("expiresAt", java.time.Instant.ofEpochMilli(e.getValue().expiresAtMillis()).toString());
                    row.put("roles", e.getValue().roles());
                    return row;
                })
                .toList();
    }

    public int revokeAllUserSessions(UUID userId, String exceptToken) {
        String cleanKeep = exceptToken != null && exceptToken.startsWith("Bearer ")
                ? exceptToken.substring(7).trim() : (exceptToken != null ? exceptToken.trim() : null);
        int[] removed = {0};
        ACTIVE_SESSIONS.entrySet().removeIf(e -> {
            if (e.getValue().userId().equals(userId) && (cleanKeep == null || !e.getKey().equals(cleanKeep))) {
                removed[0]++;
                return true;
            }
            return false;
        });
        ACTIVE_REFRESH_TOKENS.entrySet().removeIf(e -> e.getValue().userId().equals(userId));

        if (authSessionRepository != null) {
            List<AuthSession> dbSessions = authSessionRepository.findByUserIdAndRevokedFalse(userId);
            for (AuthSession s : dbSessions) {
                if (cleanKeep == null || !s.getAccessToken().equals(cleanKeep)) {
                    s.setRevoked(true);
                    authSessionRepository.save(s);
                    removed[0]++;
                }
            }
        }

        if (auditLogService != null) {
            auditLogService.log(userId, "REVOKE_SESSIONS", "AppUser", userId.toString(),
                    "Revoked " + removed[0] + " active session(s)", null);
        }
        return removed[0];
    }

    public void deleteAccount(UUID userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        // Revoke all active sessions and refresh tokens (memory + persistent DB)
        revokeAllUserSessions(userId, null);

        // Anonymize user data (GDPR / Ethiopian Data Privacy compliance)
        user.setEmail("deleted_" + userId + "@ethiobridge.internal");
        user.setFullName("Deactivated Account");
        user.setPhoneNumber(null);
        user.setPasswordHash(null);
        user.setStatus("DEACTIVATED");
        user.setVerified(false);
        user.setPhoneVerified(false);
        appUserRepository.save(user);

        if (auditLogService != null) {
            auditLogService.log(userId, "DELETE_ACCOUNT", "AppUser", userId.toString(), "Account deactivated and personal data anonymized", null);
        }
    }

    private void evictExpiredMemoryStores() {
        if (ACTIVE_SESSIONS.size() > 5000) {
            ACTIVE_SESSIONS.entrySet().removeIf(e -> e.getValue().isExpired());
        }
        if (ACTIVE_REFRESH_TOKENS.size() > 5000) {
            ACTIVE_REFRESH_TOKENS.entrySet().removeIf(e -> e.getValue().isExpired());
        }
        if (PASSWORD_RESET_TOKENS.size() > 1000) {
            PASSWORD_RESET_TOKENS.entrySet().removeIf(e -> e.getValue().isExpired());
        }
        if (REGISTRATION_PHONE_VERIFICATIONS.size() > 2000) {
            REGISTRATION_PHONE_VERIFICATIONS.entrySet().removeIf(e -> e.getValue().isExpired());
        }
        if (FAILED_ATTEMPTS.size() > 2000) {
            long now = System.currentTimeMillis();
            FAILED_ATTEMPTS.entrySet().removeIf(e -> (now - e.getValue().lastAttemptTime()) > LOCK_TIME_MILLIS);
        }
    }

    public List<String> resolveRoles(AppUser user) {
        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            return new ArrayList<>(user.getRoles());
        }
        List<String> roles = new ArrayList<>();
        if (seekerProfileRepository.findByUserId(user.getId()).isPresent()) {
            roles.add("SEEKER");
        }
        if (providerProfileRepository.findByUserId(user.getId()).isPresent()) {
            roles.add("PROVIDER");
        }
        if (roles.isEmpty()) {
            roles.add("SEEKER");
        }
        user.setRoles(new HashSet<>(roles));
        appUserRepository.save(user);
        return roles;
    }

    public void logout(String token) {
        if (token != null) {
            String cleanToken = token.startsWith("Bearer ") ? token.substring(7).trim() : token.trim();
            ACTIVE_SESSIONS.remove(cleanToken);
            if (authSessionRepository != null) {
                authSessionRepository.findByAccessTokenAndRevokedFalse(cleanToken).ifPresent(s -> {
                    s.setRevoked(true);
                    authSessionRepository.save(s);
                });
            }
        }
    }

    public Authentication getAuthenticationForToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        SessionDetails session = ACTIVE_SESSIONS.get(token);
        if (session == null && authSessionRepository != null) {
            AuthSession dbSession = authSessionRepository.findByAccessTokenAndRevokedFalse(token).orElse(null);
            if (dbSession != null) {
                if (OffsetDateTime.now().isAfter(dbSession.getExpiresAt())) {
                    dbSession.setRevoked(true);
                    authSessionRepository.save(dbSession);
                    return null;
                }
                List<String> roles = Arrays.stream(dbSession.getRolesCsv().split(","))
                        .map(String::trim)
                        .filter(r -> !r.isEmpty())
                        .toList();
                session = new SessionDetails(
                        dbSession.getUsername(),
                        dbSession.getUserId(),
                        roles,
                        dbSession.getExpiresAt().toInstant().toEpochMilli()
                );
                ACTIVE_SESSIONS.put(token, session);
            }
        }
        if (session == null) {
            return null;
        }

        if (session.isExpired()) {
            ACTIVE_SESSIONS.remove(token);
            return null;
        }

        List<SimpleGrantedAuthority> authorities = session.roles.stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toList();

        return new UsernamePasswordAuthenticationToken(session.username, token, authorities);
    }

    @Transactional(readOnly = true)
    public AppUser findUserByEmail(String email) {
        if (email == null || email.isBlank()) return null;
        return appUserRepository.findByEmail(email.trim().toLowerCase()).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<com.ethiobridge.dto.DemoPersonaDto> getDemoPersonas() {
        List<String> emails = List.of(
                "seeker1@ethiobridge.et",
                "provider1@ethiobridge.et",
                "provider2@ethiobridge.et",
                "dualuser@ethiobridge.et",
                "admin@ethiobridge.et"
        );

        List<com.ethiobridge.dto.DemoPersonaDto> personas = new ArrayList<>();
        for (String email : emails) {
            Optional<AppUser> userOpt = appUserRepository.findByEmail(email);
            if (userOpt.isPresent()) {
                AppUser u = userOpt.get();
                String personaKey = email.split("@")[0];
                List<String> userRoles = resolveRoles(u);

                String roleBadge = "Member";
                String description = "";

                if (userRoles.contains("ADMIN")) {
                    roleBadge = "Platform Admin";
                    description = "Governance, taxonomy & platform verification";
                } else if (userRoles.contains("SEEKER") && userRoles.contains("PROVIDER")) {
                    roleBadge = "Dual Role (Client & Electrician)";
                    description = "Contract client & licensed trade professional";
                } else if (userRoles.contains("PROVIDER")) {
                    Optional<ProviderProfile> profOpt = providerProfileRepository.findByUserId(u.getId());
                    if (profOpt.isPresent() && profOpt.get().getHeadline() != null) {
                        roleBadge = profOpt.get().getHeadline();
                        description = profOpt.get().getBio() != null ? profOpt.get().getBio() : "";
                    } else {
                        roleBadge = "Verified Talent Provider";
                        description = "Professional service provider & talent specialist";
                    }
                } else if (userRoles.contains("SEEKER")) {
                    Optional<SeekerProfile> seekerOpt = seekerProfileRepository.findByUserId(u.getId());
                    if (seekerOpt.isPresent() && seekerOpt.get().getHeadline() != null) {
                        roleBadge = seekerOpt.get().getHeadline();
                        description = seekerOpt.get().getBio() != null ? seekerOpt.get().getBio() : "";
                    } else {
                        roleBadge = "Talent Seeker / Client";
                        description = "Hiring top engineering and trade talent across Ethiopia";
                    }
                }

                personas.add(new com.ethiobridge.dto.DemoPersonaDto(
                        personaKey,
                        u.getId(),
                        u.getFullName(),
                        u.getEmail(),
                        roleBadge,
                        description,
                        userRoles
                ));
            }
        }
        return personas;
    }
}
