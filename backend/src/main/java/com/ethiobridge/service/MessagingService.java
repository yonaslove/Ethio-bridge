package com.ethiobridge.service;

import com.ethiobridge.config.RealtimeWebSocketHandler;
import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.Contract;
import com.ethiobridge.entity.Message;
import com.ethiobridge.entity.MessageThread;
import com.ethiobridge.repository.AppUserRepository;
import com.ethiobridge.repository.MessageRepository;
import com.ethiobridge.repository.MessageThreadRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@Transactional
public class MessagingService {

    private final MessageThreadRepository threadRepository;
    private final MessageRepository messageRepository;
    private final AppUserRepository userRepository;
    private final NotificationService notificationService;
    private final ContractService contractService;
    private final ScamDetectionService scamDetectionService;
    private RealtimeWebSocketHandler realtimeWebSocketHandler;

    public MessagingService(MessageThreadRepository threadRepository,
                            MessageRepository messageRepository,
                            AppUserRepository userRepository,
                            NotificationService notificationService,
                            @Lazy ContractService contractService,
                            ScamDetectionService scamDetectionService) {
        this.threadRepository = threadRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.contractService = contractService;
        this.scamDetectionService = scamDetectionService;
    }

    @Autowired(required = false)
    public void setRealtimeWebSocketHandler(RealtimeWebSocketHandler realtimeWebSocketHandler) {
        this.realtimeWebSocketHandler = realtimeWebSocketHandler;
    }

    public UUID findUserIdByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email address cannot be empty");
        }
        AppUser recipient = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No registered user found with email: " + email.trim()));
        return recipient.getId();
    }

    private MessageThread requireParticipantThread(UUID threadId, UUID userId) {
        MessageThread thread = threadRepository.findById(threadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Thread not found"));
        if (!thread.isParticipant(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to thread");
        }
        return thread;
    }

    public MessageThread getOrCreateThread(UUID currentUserId, UUID recipientUserId, UUID listingId, String subject) {
        if (currentUserId.equals(recipientUserId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot start a conversation with yourself");
        }

        List<MessageThread> existing = threadRepository.findBetweenUsers(currentUserId, recipientUserId);
        MessageThread matched = null;
        if (listingId != null) {
            for (MessageThread t : existing) {
                if (listingId.equals(t.getListingId())) {
                    matched = t;
                    break;
                }
            }
        }
        if (matched == null && !existing.isEmpty()) {
            matched = existing.get(0);
        }
        if (matched != null) {
            if (matched.isHiddenFor(currentUserId)) {
                matched.setHiddenFor(currentUserId, false);
                return threadRepository.save(matched);
            }
            return matched;
        }

        MessageThread newThread = new MessageThread(listingId, null, currentUserId, recipientUserId,
                subject != null && !subject.isBlank() ? subject : "Direct Inquiry");
        return threadRepository.save(newThread);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getUserThreads(UUID userId) {
        List<MessageThread> threads = threadRepository.findUserThreads(userId);
        List<Map<String, Object>> results = new ArrayList<>();

        for (MessageThread t : threads) {
            if (t.isHiddenFor(userId)) {
                continue;
            }
            UUID otherUserId = t.getParticipant1UserId().equals(userId) ? t.getParticipant2UserId() : t.getParticipant1UserId();
            AppUser otherUser = userRepository.findById(otherUserId).orElse(null);

            Map<String, Object> map = new HashMap<>();
            map.put("id", t.getId());
            map.put("listingId", t.getListingId());
            map.put("subject", t.getSubject());
            map.put("lastMessageAt", t.getLastMessageAt());
            map.put("otherUserId", otherUserId);
            map.put("otherUserName", otherUser != null ? otherUser.getFullName() : "EthioBridge User");
            map.put("otherUserEmail", otherUser != null ? otherUser.getEmail() : "");
            map.put("otherUserVerified", otherUser != null && otherUser.isVerified());

            List<Message> visibleMsgs = messageRepository.findByThreadIdOrderByCreatedAtAsc(t.getId()).stream()
                    .filter(m -> m.isVisibleTo(userId))
                    .toList();
            if (!visibleMsgs.isEmpty()) {
                Message last = visibleMsgs.get(visibleMsgs.size() - 1);
                map.put("lastMessageContent", last.getContent());
                map.put("lastMessageSenderId", last.getSenderUserId());
            }

            long unreadInThread = visibleMsgs.stream()
                    .filter(m -> m.getRecipientUserId().equals(userId) && !m.isRead())
                    .count();
            map.put("unreadCount", unreadInThread);

            results.add(map);
        }

        return results;
    }

    public List<Message> getThreadMessages(UUID threadId, UUID userId) {
        requireParticipantThread(threadId, userId);

        List<Message> visibleMessages = messageRepository.findByThreadIdOrderByCreatedAtAsc(threadId).stream()
                .filter(m -> m.isVisibleTo(userId))
                .toList();

        // Mark incoming visible messages as read
        for (Message m : visibleMessages) {
            if (m.getRecipientUserId().equals(userId) && !m.isRead()) {
                m.setRead(true);
                messageRepository.save(m);
            }
        }

        return visibleMessages;
    }

    public Message sendMessage(UUID threadId, UUID senderUserId, String content) {
        MessageThread thread = requireParticipantThread(threadId, senderUserId);

        UUID recipientUserId = thread.getParticipant1UserId().equals(senderUserId) ? thread.getParticipant2UserId() : thread.getParticipant1UserId();

        Message message = new Message(threadId, senderUserId, recipientUserId, content);
        message = messageRepository.save(message);

        thread.setLastMessageAt(OffsetDateTime.now());
        thread.setHiddenForP1(false);
        thread.setHiddenForP2(false);
        threadRepository.save(thread);

        // Automated AI Content & Scam Scan
        try {
            scamDetectionService.scanChatMessage(senderUserId, recipientUserId, thread.getListingId(), content);
        } catch (Exception e) {
            // Scanner failures should never block chat delivery
        }

        AppUser sender = userRepository.findById(senderUserId).orElse(null);
        String senderName = sender != null ? sender.getFullName() : "A user";
        notificationService.sendNotification(
                recipientUserId,
                "New Message from " + senderName,
                content.length() > 60 ? content.substring(0, 57) + "..." : content,
                "MESSAGE",
                "/messages?threadId=" + threadId
        );

        if (realtimeWebSocketHandler != null) {
            Map<String, Object> msgPayload = new HashMap<>();
            msgPayload.put("id", message.getId());
            msgPayload.put("threadId", message.getThreadId());
            msgPayload.put("senderUserId", message.getSenderUserId());
            msgPayload.put("recipientUserId", message.getRecipientUserId());
            msgPayload.put("senderName", senderName);
            msgPayload.put("content", message.getContent());
            msgPayload.put("isRead", message.isRead());
            msgPayload.put("createdAt", message.getCreatedAt());
            realtimeWebSocketHandler.sendToUser(recipientUserId, "CHAT_MESSAGE", msgPayload);
            realtimeWebSocketHandler.sendToUser(senderUserId, "CHAT_MESSAGE", msgPayload);
        }

        return message;
    }

    public Map<String, Object> sendCallSignal(UUID threadId, UUID callerUserId, String signalType, String roomUrl) {
        MessageThread thread = threadRepository.findById(threadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Thread not found"));

        if (!thread.getParticipant1UserId().equals(callerUserId) && !thread.getParticipant2UserId().equals(callerUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to thread");
        }

        UUID recipientUserId = thread.getParticipant1UserId().equals(callerUserId)
                ? thread.getParticipant2UserId()
                : thread.getParticipant1UserId();

        AppUser caller = userRepository.findById(callerUserId).orElse(null);
        String callerName = caller != null ? caller.getFullName() : "EthioBridge Member";

        Map<String, Object> signalPayload = new HashMap<>();
        signalPayload.put("threadId", threadId.toString());
        signalPayload.put("callerUserId", callerUserId.toString());
        signalPayload.put("callerName", callerName);
        signalPayload.put("signalType", signalType != null ? signalType : "CALL_RINGING");
        signalPayload.put("roomUrl", roomUrl != null ? roomUrl : "");

        if (realtimeWebSocketHandler != null) {
            realtimeWebSocketHandler.sendToUser(recipientUserId, "CALL_SIGNAL", signalPayload);
        }

        return signalPayload;
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID userId) {
        return messageRepository.countUnreadByRecipient(userId);
    }

    public Map<String, Object> createOfferInThread(UUID threadId, UUID senderUserId, Map<String, Object> req) {
        MessageThread thread = threadRepository.findById(threadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Thread not found"));

        if (!thread.getParticipant1UserId().equals(senderUserId) && !thread.getParticipant2UserId().equals(senderUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to thread");
        }

        UUID providerUserId = thread.getParticipant1UserId().equals(senderUserId) ? thread.getParticipant2UserId() : thread.getParticipant1UserId();

        UUID listingId = thread.getListingId();
        if (req.get("listingId") != null && !req.get("listingId").toString().isBlank() && !"null".equalsIgnoreCase(req.get("listingId").toString())) {
            listingId = UUID.fromString(req.get("listingId").toString());
        }

        UUID applicationId = thread.getApplicationId();
        if (req.get("applicationId") != null && !req.get("applicationId").toString().isBlank() && !"null".equalsIgnoreCase(req.get("applicationId").toString())) {
            applicationId = UUID.fromString(req.get("applicationId").toString());
        }

        String title = (String) req.getOrDefault("title", "Project Contract Agreement");
        String terms = (String) req.getOrDefault("terms", "Deliverables and milestones as agreed in chat discussion.");
        BigDecimal totalAmount = new BigDecimal(req.getOrDefault("totalAmount", "1000.00").toString());

        List<Map<String, Object>> milestones = (List<Map<String, Object>>) req.get("milestones");

        Contract contract = contractService.createContract(senderUserId, listingId, applicationId, providerUserId, title, terms, totalAmount, milestones);

        String offerContent = "[CONTRACT_OFFER:{\"contractId\":\"" + contract.getId() + "\",\"title\":\"" + title.replace("\"", "\\\"") + "\",\"amount\":" + totalAmount + "}] I have sent you an official escrow contract offer for \"" + title + "\" (" + totalAmount + " ETB). Please review and proceed to escrow funding.";
        Message offerMsg = sendMessage(threadId, senderUserId, offerContent);

        Map<String, Object> resp = new HashMap<>();
        resp.put("contract", contract);
        resp.put("message", offerMsg);
        return resp;
    }

    public Message editMessage(UUID messageId, UUID userId, String newContent) {
        if (newContent == null || newContent.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Edited message content cannot be empty");
        }
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
        if (!message.getSenderUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender can edit this message");
        }
        if (message.isDeletedForEveryone() || message.isDeletedForSender()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot edit a deleted message");
        }
        String existing = message.getContent() != null ? message.getContent() : "";
        if (existing.contains("[CONTRACT_OFFER:") || existing.contains("[Video Interview Room]")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "System offer or interview cards cannot be edited");
        }

        message.setContent(newContent.trim());
        message.setEditedAt(OffsetDateTime.now());
        Message saved = messageRepository.save(message);

        if (realtimeWebSocketHandler != null) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("id", saved.getId());
            payload.put("threadId", saved.getThreadId());
            payload.put("content", saved.getContent());
            payload.put("editedAt", saved.getEditedAt());
            realtimeWebSocketHandler.sendToUser(saved.getRecipientUserId(), "CHAT_MESSAGE_UPDATED", payload);
            realtimeWebSocketHandler.sendToUser(saved.getSenderUserId(), "CHAT_MESSAGE_UPDATED", payload);
        }
        return saved;
    }

    public Map<String, Object> deleteMessages(Collection<UUID> messageIds, UUID userId, boolean forEveryone) {
        if (messageIds == null || messageIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one message ID is required");
        }
        List<Message> found = messageRepository.findByIdIn(messageIds);
        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No matching messages found");
        }

        int deletedCount = 0;
        List<UUID> deletedIds = new ArrayList<>();
        Set<UUID> affectedRecipients = new HashSet<>();

        for (Message msg : found) {
            boolean isSender = msg.getSenderUserId().equals(userId);
            boolean isRecipient = msg.getRecipientUserId().equals(userId);
            if (!isSender && !isRecipient) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to delete message");
            }

            if (forEveryone) {
                if (!isSender) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender can delete a message for everyone");
                }
                msg.setDeletedForEveryone(true);
                msg.setDeletedForSender(true);
                msg.setDeletedForRecipient(true);
                affectedRecipients.add(msg.getRecipientUserId());
            } else {
                if (isSender) {
                    msg.setDeletedForSender(true);
                } else {
                    msg.setDeletedForRecipient(true);
                }
            }
            messageRepository.save(msg);
            deletedIds.add(msg.getId());
            deletedCount++;
        }

        if (forEveryone && realtimeWebSocketHandler != null && !deletedIds.isEmpty()) {
            Map<String, Object> payload = Map.of("messageIds", deletedIds, "forEveryone", true);
            realtimeWebSocketHandler.sendToUser(userId, "CHAT_MESSAGES_DELETED", payload);
            for (UUID r : affectedRecipients) {
                realtimeWebSocketHandler.sendToUser(r, "CHAT_MESSAGES_DELETED", payload);
            }
        }

        return Map.of("deletedCount", deletedCount, "deletedIds", deletedIds, "forEveryone", forEveryone);
    }

    public Map<String, Object> clearThreadMessages(UUID threadId, UUID userId) {
        requireParticipantThread(threadId, userId);
        List<Message> msgs = messageRepository.findByThreadIdOrderByCreatedAtAsc(threadId);
        int clearedCount = 0;
        for (Message m : msgs) {
            if (!m.isVisibleTo(userId)) continue;
            if (m.getSenderUserId().equals(userId)) {
                m.setDeletedForSender(true);
            } else if (m.getRecipientUserId().equals(userId)) {
                m.setDeletedForRecipient(true);
            }
            messageRepository.save(m);
            clearedCount++;
        }
        return Map.of("threadId", threadId, "clearedCount", clearedCount);
    }

    public Map<String, Object> deleteThreads(Collection<UUID> threadIds, UUID userId) {
        if (threadIds == null || threadIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one thread ID is required");
        }
        int deletedThreads = 0;
        for (UUID tid : threadIds) {
            MessageThread thread = requireParticipantThread(tid, userId);
            thread.setHiddenFor(userId, true);
            threadRepository.save(thread);
            clearThreadMessages(tid, userId);
            deletedThreads++;
        }
        return Map.of("deletedThreads", deletedThreads);
    }

    public Map<String, Object> setThreadReadStatus(UUID threadId, UUID userId, boolean read) {
        requireParticipantThread(threadId, userId);
        List<Message> visible = messageRepository.findByThreadIdOrderByCreatedAtAsc(threadId).stream()
                .filter(m -> m.isVisibleTo(userId))
                .toList();
        int updated = 0;
        if (read) {
            for (Message m : visible) {
                if (m.getRecipientUserId().equals(userId) && !m.isRead()) {
                    m.setRead(true);
                    messageRepository.save(m);
                    updated++;
                }
            }
        } else {
            for (int i = visible.size() - 1; i >= 0; i--) {
                Message m = visible.get(i);
                if (m.getRecipientUserId().equals(userId)) {
                    m.setRead(false);
                    messageRepository.save(m);
                    updated++;
                    break;
                }
            }
        }
        return Map.of("threadId", threadId, "read", read, "updatedMessages", updated);
    }
}
