package com.ethiobridge.config;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.repository.AppUserRepository;
import com.ethiobridge.service.AuthService;
import com.ethiobridge.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RealtimeWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(RealtimeWebSocketHandler.class);

    private final Map<UUID, Set<WebSocketSession>> userSessions = new ConcurrentHashMap<>();
    private final Map<String, UUID> sessionToUser = new ConcurrentHashMap<>();

    private final AuthService authService;
    private final UserService userService;
    private final AppUserRepository appUserRepository;
    private final ObjectMapper objectMapper;
    private final boolean demoAuthEnabled;

    private JwtDecoder jwtDecoder;
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    public RealtimeWebSocketHandler(@Lazy AuthService authService,
                                      @Lazy UserService userService,
                                      @Lazy AppUserRepository appUserRepository,
                                      ObjectMapper objectMapper,
                                      @Value("${app.security.demo-auth.enabled:false}") boolean demoAuthEnabled) {
        this.authService = authService;
        this.userService = userService;
        this.appUserRepository = appUserRepository;
        this.objectMapper = objectMapper;
        this.demoAuthEnabled = demoAuthEnabled;
    }

    @Autowired(required = false)
    public void setJwtBeans(@Lazy JwtDecoder jwtDecoder, @Lazy JwtAuthenticationConverter jwtAuthenticationConverter) {
        this.jwtDecoder = jwtDecoder;
        this.jwtAuthenticationConverter = jwtAuthenticationConverter;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String token = extractToken(session);
        Authentication auth = resolveAuthentication(token);
        if (auth == null) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Authentication required"));
            return;
        }

        try {
            AppUser user = userService.getOrCreateCurrentUser(auth);
            UUID userId = user.getId();
            userSessions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(session);
            sessionToUser.put(session.getId(), userId);

            sendRaw(session, Map.of(
                    "type", "CONNECTED",
                    "timestamp", OffsetDateTime.now().toString(),
                    "payload", Map.of("userId", userId.toString())
            ));
        } catch (Exception ex) {
            log.warn("WebSocket user resolution failed: {}", ex.getMessage());
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Invalid session"));
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String text = message.getPayload();
        if ("PING".equalsIgnoreCase(text) || text.contains("\"PING\"")) {
            sendRaw(session, Map.of("type", "PONG", "timestamp", OffsetDateTime.now().toString()));
            return;
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> incoming = objectMapper.readValue(text, Map.class);
            Object rawType = incoming.get("type");
            Object rawTarget = incoming.get("targetUserId");
            if (rawType == null || rawTarget == null) {
                return;
            }
            String type = rawType.toString().trim().toUpperCase();
            if (!Set.of("WEBRTC_OFFER", "WEBRTC_ANSWER", "WEBRTC_ICE", "WEBRTC_JOIN", "WEBRTC_HANGUP", "CALL_SIGNAL").contains(type)) {
                return;
            }
            UUID senderUserId = sessionToUser.get(session.getId());
            if (senderUserId == null) {
                return;
            }
            UUID targetUserId = UUID.fromString(rawTarget.toString().trim());
            Map<String, Object> payload = new LinkedHashMap<>();
            Object inner = incoming.get("payload");
            if (inner instanceof Map<?, ?> map) {
                map.forEach((k, v) -> {
                    if (k != null) payload.put(k.toString(), v);
                });
            }
            payload.put("fromUserId", senderUserId.toString());
            sendToUser(targetUserId, type, payload);
        } catch (Exception ex) {
            log.debug("Ignored invalid WebSocket payload: {}", ex.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        UUID userId = sessionToUser.remove(session.getId());
        if (userId != null) {
            Set<WebSocketSession> sessions = userSessions.get(userId);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    userSessions.remove(userId);
                }
            }
        }
    }

    public void sendToUser(UUID userId, String type, Object payload) {
        if (userId == null) return;
        Set<WebSocketSession> sessions = userSessions.get(userId);
        if (sessions == null || sessions.isEmpty()) return;

        Map<String, Object> envelope = Map.of(
                "type", type,
                "timestamp", OffsetDateTime.now().toString(),
                "payload", payload != null ? payload : Map.of()
        );

        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                sendRaw(session, envelope);
            }
        }
    }

    private void sendRaw(WebSocketSession session, Object data) {
        try {
            synchronized (session) {
                if (session.isOpen()) {
                    String json = objectMapper.writeValueAsString(data);
                    session.sendMessage(new TextMessage(json));
                }
            }
        } catch (Exception ex) {
            log.debug("WebSocket send failed for session {}: {}", session.getId(), ex.getMessage());
        }
    }

    private String extractToken(WebSocketSession session) {
        if (session.getUri() != null) {
            String tokenParam = UriComponentsBuilder.fromUri(session.getUri())
                    .build()
                    .getQueryParams()
                    .getFirst("token");
            if (tokenParam != null && !tokenParam.isBlank()) {
                return tokenParam.trim();
            }
        }
        List<String> authHeaders = session.getHandshakeHeaders().get("Authorization");
        if (authHeaders != null && !authHeaders.isEmpty()) {
            String h = authHeaders.get(0);
            if (h.startsWith("Bearer ")) {
                return h.substring(7).trim();
            }
        }
        return null;
    }

    private Authentication resolveAuthentication(String token) {
        if (token == null || token.isBlank()) return null;

        if (token.startsWith("eb-")) {
            return authService.getAuthenticationForToken(token);
        }

        if (demoAuthEnabled && token.startsWith("demo-")) {
            String selected = token.substring("demo-".length()).trim().toLowerCase();
            String email = selected.contains("@") ? selected : selected + "@ethiobridge.et";
            Optional<AppUser> userOpt = appUserRepository.findByEmail(email);
            if (userOpt.isPresent()) {
                List<SimpleGrantedAuthority> authorities = authService.resolveRoles(userOpt.get()).stream()
                        .map(r -> new SimpleGrantedAuthority("ROLE_" + r.toUpperCase()))
                        .toList();
                return new UsernamePasswordAuthenticationToken(email, null, authorities);
            }
        }

        if (jwtDecoder != null && jwtAuthenticationConverter != null) {
            try {
                Jwt jwt = jwtDecoder.decode(token);
                return jwtAuthenticationConverter.convert(jwt);
            } catch (Exception ex) {
                log.debug("WebSocket JWT validation failed: {}", ex.getMessage());
            }
        }
        return null;
    }
}
