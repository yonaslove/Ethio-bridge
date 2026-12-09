package com.ethiobridge.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "message_thread")
public class MessageThread {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "listing_id")
    private UUID listingId;

    @Column(name = "application_id")
    private UUID applicationId;

    @Column(name = "participant1_user_id", nullable = false)
    private UUID participant1UserId;

    @Column(name = "participant2_user_id", nullable = false)
    private UUID participant2UserId;

    @Column(nullable = false)
    private String subject;

    @Column(name = "last_message_at", nullable = false)
    private OffsetDateTime lastMessageAt = OffsetDateTime.now();

    @Column(name = "hidden_for_p1", nullable = false)
    private boolean hiddenForP1 = false;

    @Column(name = "hidden_for_p2", nullable = false)
    private boolean hiddenForP2 = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public MessageThread() {}

    public MessageThread(UUID listingId, UUID applicationId, UUID participant1UserId, UUID participant2UserId, String subject) {
        this.listingId = listingId;
        this.applicationId = applicationId;
        this.participant1UserId = participant1UserId;
        this.participant2UserId = participant2UserId;
        this.subject = subject;
        this.lastMessageAt = OffsetDateTime.now();
        this.createdAt = OffsetDateTime.now();
    }

    public boolean isParticipant(UUID userId) {
        return userId != null && (userId.equals(participant1UserId) || userId.equals(participant2UserId));
    }

    public boolean isHiddenFor(UUID userId) {
        if (userId == null) return false;
        if (userId.equals(participant1UserId)) return hiddenForP1;
        if (userId.equals(participant2UserId)) return hiddenForP2;
        return false;
    }

    public void setHiddenFor(UUID userId, boolean hidden) {
        if (userId == null) return;
        if (userId.equals(participant1UserId)) {
            this.hiddenForP1 = hidden;
        } else if (userId.equals(participant2UserId)) {
            this.hiddenForP2 = hidden;
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getListingId() { return listingId; }
    public void setListingId(UUID listingId) { this.listingId = listingId; }

    public UUID getApplicationId() { return applicationId; }
    public void setApplicationId(UUID applicationId) { this.applicationId = applicationId; }

    public UUID getParticipant1UserId() { return participant1UserId; }
    public void setParticipant1UserId(UUID participant1UserId) { this.participant1UserId = participant1UserId; }

    public UUID getParticipant2UserId() { return participant2UserId; }
    public void setParticipant2UserId(UUID participant2UserId) { this.participant2UserId = participant2UserId; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public OffsetDateTime getLastMessageAt() { return lastMessageAt; }
    public void setLastMessageAt(OffsetDateTime lastMessageAt) { this.lastMessageAt = lastMessageAt; }

    public boolean isHiddenForP1() { return hiddenForP1; }
    public void setHiddenForP1(boolean hiddenForP1) { this.hiddenForP1 = hiddenForP1; }

    public boolean isHiddenForP2() { return hiddenForP2; }
    public void setHiddenForP2(boolean hiddenForP2) { this.hiddenForP2 = hiddenForP2; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
