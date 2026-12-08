package com.ethiobridge.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "employer_team_members")
public class EmployerTeamMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Column(name = "member_user_id")
    private UUID memberUserId;

    @Column(name = "member_email", nullable = false, length = 255)
    private String memberEmail;

    @Column(name = "member_name", length = 150)
    private String memberName;

    @Column(name = "role", nullable = false, length = 40)
    private String role = "HIRING_MANAGER"; // ADMIN, HIRING_MANAGER, INTERVIEWER, FINANCE_APPROVER

    @Column(name = "status", nullable = false, length = 30)
    private String status = "INVITED"; // INVITED, ACTIVE, REVOKED

    @Column(name = "invited_at", nullable = false)
    private OffsetDateTime invitedAt = OffsetDateTime.now();

    @Column(name = "accepted_at")
    private OffsetDateTime acceptedAt;

    public EmployerTeamMember() {}

    public EmployerTeamMember(UUID ownerUserId, UUID memberUserId, String memberEmail, String memberName, String role) {
        this.ownerUserId = ownerUserId;
        this.memberUserId = memberUserId;
        this.memberEmail = memberEmail;
        this.memberName = memberName;
        this.role = role != null && !role.isBlank() ? role.toUpperCase() : "HIRING_MANAGER";
        this.invitedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getOwnerUserId() { return ownerUserId; }
    public UUID getMemberUserId() { return memberUserId; }
    public void setMemberUserId(UUID memberUserId) { this.memberUserId = memberUserId; }
    public String getMemberEmail() { return memberEmail; }
    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public OffsetDateTime getInvitedAt() { return invitedAt; }
    public OffsetDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(OffsetDateTime acceptedAt) { this.acceptedAt = acceptedAt; }
}
