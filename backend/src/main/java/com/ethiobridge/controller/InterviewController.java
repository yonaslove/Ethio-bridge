package com.ethiobridge.controller;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.service.InterviewService;
import com.ethiobridge.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/interviews")
@PreAuthorize("isAuthenticated()")
public class InterviewController {

    private final InterviewService interviewService;
    private final UserService userService;

    @Value("${app.webrtc.stun-urls:stun:stun.l.google.com:19302,stun:stun1.l.google.com:19302}")
    private String stunUrls;

    @Value("${app.webrtc.turn-url:}")
    private String turnUrl;

    @Value("${app.webrtc.turn-username:}")
    private String turnUsername;

    @Value("${app.webrtc.turn-credential:}")
    private String turnCredential;

    public InterviewController(InterviewService interviewService, UserService userService) {
        this.interviewService = interviewService;
        this.userService = userService;
    }

    @GetMapping("/ice-config")
    public ResponseEntity<Map<String, Object>> getIceConfiguration() {
        List<Map<String, Object>> iceServers = new ArrayList<>();
        List<String> stuns = Arrays.stream(stunUrls.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
        if (!stuns.isEmpty()) {
            iceServers.add(Map.of("urls", stuns));
        }
        boolean turnConfigured = turnUrl != null && !turnUrl.isBlank();
        if (turnConfigured) {
            Map<String, Object> turn = new LinkedHashMap<>();
            turn.put("urls", turnUrl.trim());
            if (turnUsername != null && !turnUsername.isBlank()) {
                turn.put("username", turnUsername.trim());
            }
            if (turnCredential != null && !turnCredential.isBlank()) {
                turn.put("credential", turnCredential.trim());
            }
            iceServers.add(turn);
        }
        return ResponseEntity.ok(Map.of(
                "iceServers", iceServers,
                "turnEnabled", turnConfigured,
                "signalingPath", "/ws/events"
        ));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> scheduleInterview(@RequestBody Map<String, Object> body, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        Map<String, Object> created = interviewService.scheduleInterview(user.getId(), body);
        return ResponseEntity.ok(created);
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getMyInterviews(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(interviewService.getUserInterviews(user.getId()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(@PathVariable UUID id,
                                                            @RequestBody Map<String, String> body,
                                                            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String status = body.get("status");
        String notes = body.get("notes");
        Map<String, Object> updated = interviewService.updateInterviewStatus(user.getId(), id, status, notes);
        return ResponseEntity.ok(updated);
    }
}
