package com.ethiobridge.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "message")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "thread_id", nullable = false)
    private UUID threadId;

    @Column(name = "sender_user_id", nullable = false)
    private UUID senderUserId;

    @Column(name = "recipient_user_id", nullable = false)
    private UUID recipientUserId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "is_read", nullable = false)
    private boolean isRead = false;

    @Column(name = "deleted_for_sender", nullable = false)
    private boolean deletedForSender = false;

    @Column(name = "deleted_for_recipient", nullable = false)
    private boolean deletedForRecipient = false;

    @Column(name = "deleted_for_everyone", nullable = false)
    private boolean deletedForEveryone = false;

    @Column(name = "edited_at")
    private OffsetDateTime editedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Message() {}

    public Message(UUID threadId, UUID senderUserId, UUID recipientUserId, String content) {
        this.threadId = threadId;
        this.senderUserId = senderUserId;
        this.recipientUserId = recipientUserId;
        this.content = content;
        this.isRead = false;
        this.createdAt = OffsetDateTime.now();
    }

    public boolean isVisibleTo(UUID userId) {
        if (userId == null || deletedForEveryone) {
            return false;
        }
        if (userId.equals(senderUserId)) {
            return !deletedForSender;
        }
        if (userId.equals(recipientUserId)) {
            return !deletedForRecipient;
        }
        return false;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getThreadId() { return threadId; }
    public void setThreadId(UUID threadId) { this.threadId = threadId; }

    public UUID getSenderUserId() { return senderUserId; }
    public void setSenderUserId(UUID senderUserId) { this.senderUserId = senderUserId; }

    public UUID getRecipientUserId() { return recipientUserId; }
    public void setRecipientUserId(UUID recipientUserId) { this.recipientUserId = recipientUserId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }

    public boolean isDeletedForSender() { return deletedForSender; }
    public void setDeletedForSender(boolean deletedForSender) { this.deletedForSender = deletedForSender; }

    public boolean isDeletedForRecipient() { return deletedForRecipient; }
    public void setDeletedForRecipient(boolean deletedForRecipient) { this.deletedForRecipient = deletedForRecipient; }

    public boolean isDeletedForEveryone() { return deletedForEveryone; }
    public void setDeletedForEveryone(boolean deletedForEveryone) { this.deletedForEveryone = deletedForEveryone; }

    public OffsetDateTime getEditedAt() { return editedAt; }
    public void setEditedAt(OffsetDateTime editedAt) { this.editedAt = editedAt; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
