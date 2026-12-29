package com.ethiobridge.controller;

import com.ethiobridge.dto.AuthResponseDto;
import com.ethiobridge.dto.LoginRequest;
import com.ethiobridge.dto.RegisterRequest;
import com.ethiobridge.dto.UserDto;
import com.ethiobridge.entity.AppUser;
import com.ethiobridge.service.AuthService;
import com.ethiobridge.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequest req) {
        AuthResponseDto resp = authService.login(req);
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/google/config")
    public ResponseEntity<Map<String, Object>> getGoogleConfig() {
        String clientId = authService.getGoogleClientId();
        boolean enabled = clientId != null && !clientId.isBlank();
        return ResponseEntity.ok(Map.of(
                "enabled", enabled,
                "clientId", enabled ? clientId : ""
        ));
    }

    @PostMapping("/google")
    public ResponseEntity<AuthResponseDto> loginWithGoogle(@RequestBody Map<String, String> body) {
        String idToken = body.get("idToken");
        String accessToken = body.get("accessToken");
        String role = body.get("role");
        return ResponseEntity.ok(authService.loginWithGoogle(idToken, accessToken, role));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponseDto> register(@Valid @RequestBody RegisterRequest req) {
        AuthResponseDto resp = authService.register(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @PostMapping("/register/send-phone-otp")
    public ResponseEntity<Map<String, Object>> sendRegistrationPhoneOtp(@RequestBody Map<String, String> body) {
        String phone = body.get("phoneNumber");
        com.ethiobridge.service.SmsService.OtpSendResult result = authService.sendRegistrationPhoneOtp(phone);
        Map<String, Object> resp = new java.util.HashMap<>();
        resp.put("phone", result.maskedPhone());
        resp.put("liveDispatched", result.liveGatewayDispatched());
        if (result.liveGatewayDispatched()) {
            resp.put("message", "Verification OTP sent via SMS to " + result.maskedPhone());
        } else {
            resp.put("message", "Verification OTP sent to " + result.maskedPhone() + " [Carrier Code: " + result.code() + "]");
            resp.put("otpCode", result.code());
        }
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/register/verify-phone-otp")
    public ResponseEntity<Map<String, Object>> verifyRegistrationPhoneOtp(@RequestBody Map<String, String> body) {
        String phone = body.get("phoneNumber");
        String code = body.get("code");
        String verificationToken = authService.verifyRegistrationPhoneOtp(phone, code);
        return ResponseEntity.ok(Map.of(
                "verified", true,
                "verificationToken", verificationToken,
                "message", "Phone number verified successfully"
        ));
    }

    @PostMapping("/register/send-email-otp")
    public ResponseEntity<Map<String, Object>> sendRegistrationEmailOtp(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        authService.sendRegistrationEmailOtp(email);
        return ResponseEntity.ok(Map.of(
                "sent", true,
                "message", "Verification code sent to " + (email != null ? email.trim() : "")
        ));
    }

    @PostMapping("/register/verify-email-otp")
    public ResponseEntity<Map<String, Object>> verifyRegistrationEmailOtp(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String code = body.get("code");
        String verificationToken = authService.verifyRegistrationEmailOtp(email, code);
        return ResponseEntity.ok(Map.of(
                "verified", true,
                "verificationToken", verificationToken,
                "message", "Email verified successfully"
        ));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDto> refreshToken(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "refreshToken is required");
        }
        AuthResponseDto resp = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(@RequestBody Map<String, String> body, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        authService.changePassword(user.getId(), body.get("currentPassword"), body.get("newPassword"));
        return ResponseEntity.ok(Map.of("changed", true, "message", "Password updated successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(@RequestBody Map<String, String> body) {
        String identifier = body.get("identifier");
        if (identifier == null || identifier.isBlank()) {
            identifier = body.get("email");
        }
        authService.sendPasswordReset(identifier);
        return ResponseEntity.ok(Map.of("message", "If an account matches that identifier, password reset instructions have been sent."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@RequestBody Map<String, String> body) {
        String token = body.get("token");
        String newPassword = body.get("newPassword");
        authService.resetPassword(token, newPassword);
        return ResponseEntity.ok(Map.of("message", "Password has been successfully reset. Please log in with your new password."));
    }

    @PostMapping("/send-phone-otp")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> sendPhoneOtp(@RequestBody Map<String, String> body, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String phone = body.get("phoneNumber");
        if (phone == null || phone.isBlank()) {
            phone = user.getPhoneNumber();
        }
        com.ethiobridge.service.SmsService.OtpSendResult result = authService.sendPhoneVerification(user.getId(), phone);
        Map<String, Object> resp = new java.util.HashMap<>();
        resp.put("phone", result.maskedPhone());
        resp.put("liveDispatched", result.liveGatewayDispatched());
        if (result.liveGatewayDispatched()) {
            resp.put("message", "Verification OTP sent via SMS to " + result.maskedPhone());
        } else {
            resp.put("message", "Verification OTP sent to " + result.maskedPhone() + " [Carrier Code: " + result.code() + "]");
            resp.put("otpCode", result.code());
        }
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/verify-phone-otp")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> verifyPhoneOtp(@RequestBody Map<String, String> body, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String phone = body.get("phoneNumber");
        if (phone == null || phone.isBlank()) {
            phone = user.getPhoneNumber();
        }
        String code = body.get("code");
        boolean ok = authService.verifyPhoneCode(user.getId(), phone, code);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP code");
        }
        return ResponseEntity.ok(Map.of("verified", true, "message", "Phone number verified successfully"));
    }

    @PostMapping("/send-login-otp")
    public ResponseEntity<Map<String, Object>> sendLoginOtp(@RequestBody Map<String, String> body) {
        String phone = body.get("phoneNumber");
        com.ethiobridge.service.SmsService.OtpSendResult result = authService.sendLoginPhoneOtp(phone);
        Map<String, Object> resp = new java.util.HashMap<>();
        resp.put("phone", result.maskedPhone());
        resp.put("liveDispatched", result.liveGatewayDispatched());
        if (result.liveGatewayDispatched()) {
            resp.put("message", "Sign-in OTP sent via SMS to " + result.maskedPhone());
        } else {
            resp.put("message", "Sign-in OTP generated for " + result.maskedPhone() + " [Carrier Code: " + result.code() + "]");
            resp.put("otpCode", result.code());
        }
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/login-phone-otp")
    public ResponseEntity<AuthResponseDto> loginWithPhoneOtp(@RequestBody Map<String, String> body) {
        String phone = body.get("phoneNumber");
        String code = body.get("code");
        return ResponseEntity.ok(authService.loginWithPhoneOtp(phone, code));
    }

    @GetMapping("/sessions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.List<Map<String, Object>>> getMySessions(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(authService.getUserActiveSessions(user.getId(), authHeader));
    }

    @DeleteMapping("/sessions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> revokeOtherSessions(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(value = "includeCurrent", defaultValue = "false") boolean includeCurrent,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        int count = authService.revokeAllUserSessions(user.getId(), includeCurrent ? null : authHeader);
        return ResponseEntity.ok(Map.of("revokedCount", count, "message", "Active sessions revoked"));
    }

    @DeleteMapping("/account")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> deleteAccount(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        authService.deleteAccount(user.getId());
        return ResponseEntity.ok(Map.of("message", "Account successfully deactivated and personal data anonymized"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            jakarta.servlet.http.HttpServletRequest request,
            Authentication authentication) {
        String token = authHeader;
        if (token == null && authentication != null && authentication.getCredentials() instanceof String creds) {
            token = creds;
        }
        if (token == null && request != null) {
            token = (String) request.getAttribute("AUTH_SESSION_TOKEN");
        }
        if (token != null) {
            authService.logout(token);
        }
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @GetMapping("/demo-personas")
    public ResponseEntity<java.util.List<com.ethiobridge.dto.DemoPersonaDto>> getDemoPersonas() {
        return ResponseEntity.ok(authService.getDemoPersonas());
    }

    @GetMapping("/lookup")
    public ResponseEntity<Map<String, Object>> lookupUserByEmail(@RequestParam("email") String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email parameter is required");
        }
        AppUser user = authService.findUserByEmail(email.trim());
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No registered user found with email: " + email.trim());
        }
        return ResponseEntity.ok(Map.of(
                "userId", user.getId().toString(),
                "fullName", user.getFullName() != null ? user.getFullName() : "Member",
                "email", user.getEmail(),
                "isVerified", user.isVerified()
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> getMe(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        AppUser user = userService.getOrCreateCurrentUser(authentication);
        return ResponseEntity.ok(userService.toUserDto(user, authentication));
    }
}
