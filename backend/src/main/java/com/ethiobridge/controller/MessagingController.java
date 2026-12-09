package com.ethiobridge.controller;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.Message;
import com.ethiobridge.entity.MessageThread;
import com.ethiobridge.service.MessagingService;
import com.ethiobridge.service.TranslationService;
import com.ethiobridge.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/messages")
public class MessagingController {

    private final MessagingService messagingService;
    private final UserService userService;
    private TranslationService translationService;

    public MessagingController(MessagingService messagingService, UserService userService) {
        this.messagingService = messagingService;
        this.userService = userService;
    }

    @Autowired(required = false)
    public void setTranslationService(TranslationService translationService) {
        this.translationService = translationService;
    }

    @GetMapping("/threads")
    public ResponseEntity<List<Map<String, Object>>> getMyThreads(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(messagingService.getUserThreads(user.getId()));
    }

    @PostMapping("/threads")
    public ResponseEntity<MessageThread> createOrGetThread(@RequestBody Map<String, Object> req, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        UUID recipientId = null;

        // Support lookup by recipientEmail or recipientUserId
        if (req.containsKey("recipientEmail") && req.get("recipientEmail") != null && !req.get("recipientEmail").toString().isBlank()) {
            String email = req.get("recipientEmail").toString().trim();
            recipientId = messagingService.findUserIdByEmail(email);
        } else if (req.containsKey("recipientUserId") && req.get("recipientUserId") != null) {
            recipientId = UUID.fromString(req.get("recipientUserId").toString());
        }

        if (recipientId == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "A valid registered recipientEmail or recipientUserId is required");
        }

        UUID listingId = null;
        if (req.get("listingId") != null && !req.get("listingId").toString().isBlank() && !"null".equalsIgnoreCase(req.get("listingId").toString())) {
            listingId = UUID.fromString(req.get("listingId").toString());
        }
        String subject = (String) req.getOrDefault("subject", "Inquiry");

        MessageThread thread = messagingService.getOrCreateThread(user.getId(), recipientId, listingId, subject);
        return ResponseEntity.ok(thread);
    }

    @GetMapping("/threads/{id}")
    public ResponseEntity<List<Message>> getThreadMessages(@PathVariable UUID id, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(messagingService.getThreadMessages(id, user.getId()));
    }

    @PostMapping("/threads/{id}")
    public ResponseEntity<Message> sendMessage(@PathVariable UUID id, @RequestBody Map<String, String> body, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String content = body.get("content");
        Message msg = messagingService.sendMessage(id, user.getId(), content);
        return ResponseEntity.ok(msg);
    }

    @PostMapping("/threads/{id}/offer")
    public ResponseEntity<Map<String, Object>> createOfferInThread(
            @PathVariable UUID id,
            @RequestBody Map<String, Object> req,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        Map<String, Object> result = messagingService.createOfferInThread(id, user.getId(), req);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        long count = messagingService.getUnreadCount(user.getId());
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @PostMapping("/threads/{id}/call-signal")
    public ResponseEntity<Map<String, Object>> sendCallSignal(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        String signalType = body.getOrDefault("signalType", "CALL_RINGING");
        String roomUrl = body.get("roomUrl");
        return ResponseEntity.ok(messagingService.sendCallSignal(id, user.getId(), signalType, roomUrl));
    }

    @PostMapping("/translate")
    public ResponseEntity<Map<String, Object>> translateMessage(@RequestBody Map<String, String> body) {
        String text = body.get("text");
        String targetLang = body.getOrDefault("targetLang", "en");
        if (translationService == null) {
            return ResponseEntity.ok(Map.of("translatedText", text != null ? text : "", "targetLang", targetLang));
        }
        return ResponseEntity.ok(translationService.translate(text, targetLang));
    }

    @PutMapping("/{messageId}")
    public ResponseEntity<Message> editMessage(
            @PathVariable UUID messageId,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(messagingService.editMessage(messageId, user.getId(), body.get("content")));
    }

    @DeleteMapping("/{messageId}")
    public ResponseEntity<Map<String, Object>> deleteMessage(
            @PathVariable UUID messageId,
            @RequestParam(defaultValue = "false") boolean forEveryone,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(messagingService.deleteMessages(List.of(messageId), user.getId(), forEveryone));
    }

    @PostMapping("/batch-delete")
    public ResponseEntity<Map<String, Object>> batchDeleteMessages(
            @RequestBody Map<String, Object> body,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        List<?> rawIds = (List<?>) body.getOrDefault("messageIds", List.of());
        List<UUID> ids = rawIds.stream().map(id -> UUID.fromString(String.valueOf(id))).toList();
        boolean forEveryone = Boolean.TRUE.equals(body.get("forEveryone"));
        return ResponseEntity.ok(messagingService.deleteMessages(ids, user.getId(), forEveryone));
    }

    @DeleteMapping("/threads/{id}")
    public ResponseEntity<Map<String, Object>> deleteThread(@PathVariable UUID id, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(messagingService.deleteThreads(List.of(id), user.getId()));
    }

    @PostMapping("/threads/batch-delete")
    public ResponseEntity<Map<String, Object>> batchDeleteThreads(
            @RequestBody Map<String, Object> body,
            Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        List<?> rawIds = (List<?>) body.getOrDefault("threadIds", List.of());
        List<UUID> ids = rawIds.stream().map(id -> UUID.fromString(String.valueOf(id))).toList();
        return ResponseEntity.ok(messagingService.deleteThreads(ids, user.getId()));
    }

    @PostMapping("/threads/{id}/clear")
    public ResponseEntity<Map<String, Object>> clearThread(@PathVariable UUID id, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(messagingService.clearThreadMessages(id, user.getId()));
    }

    @PostMapping("/threads/{id}/mark-read")
    public ResponseEntity<Map<String, Object>> markThreadRead(@PathVariable UUID id, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(messagingService.setThreadReadStatus(id, user.getId(), true));
    }

    @PostMapping("/threads/{id}/mark-unread")
    public ResponseEntity<Map<String, Object>> markThreadUnread(@PathVariable UUID id, Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(messagingService.setThreadReadStatus(id, user.getId(), false));
    }
}
