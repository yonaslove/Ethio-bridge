package com.ethiobridge.service;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.EmployerTeamMember;
import com.ethiobridge.repository.AppUserRepository;
import com.ethiobridge.repository.EmployerTeamMemberRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.*;

@Service
@Transactional
public class EmployerTeamService {

    private static final Set<String> VALID_ROLES = Set.of("ADMIN", "HIRING_MANAGER", "INTERVIEWER", "FINANCE_APPROVER");

    private final EmployerTeamMemberRepository teamRepository;
    private final AppUserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public EmployerTeamService(EmployerTeamMemberRepository teamRepository,
                               AppUserRepository userRepository,
                               NotificationService notificationService,
                               AuditLogService auditLogService) {
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTeamMembers(UUID ownerUserId) {
        return teamRepository.findByOwnerUserIdOrderByInvitedAtDesc(ownerUserId).stream()
                .map(this::toMap)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMyTeamMemberships(AppUser user) {
        List<EmployerTeamMember> byEmail = teamRepository.findByMemberEmailIgnoreCaseOrderByInvitedAtDesc(user.getEmail());
        List<EmployerTeamMember> byId = teamRepository.findByMemberUserIdOrderByInvitedAtDesc(user.getId());
        Map<UUID, EmployerTeamMember> merged = new LinkedHashMap<>();
        byEmail.forEach(m -> merged.put(m.getId(), m));
        byId.forEach(m -> merged.put(m.getId(), m));

        return merged.values().stream()
                .filter(m -> !"REVOKED".equalsIgnoreCase(m.getStatus()))
                .map(m -> {
                    Map<String, Object> row = new LinkedHashMap<>(toMap(m));
                    userRepository.findById(m.getOwnerUserId()).ifPresent(owner -> {
                        row.put("ownerName", owner.getFullName());
                        row.put("ownerEmail", owner.getEmail());
                    });
                    return row;
                })
                .toList();
    }

    public Map<String, Object> inviteMember(UUID ownerUserId, String email, String name, String role) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid team member email is required");
        }
        String cleanEmail = email.trim().toLowerCase();
        AppUser owner = userRepository.findById(ownerUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));
        if (owner.getEmail().equalsIgnoreCase(cleanEmail)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You are already the workspace owner");
        }

        String normalizedRole = (role != null && VALID_ROLES.contains(role.trim().toUpperCase()))
                ? role.trim().toUpperCase() : "HIRING_MANAGER";

        Optional<EmployerTeamMember> existingOpt = teamRepository.findByOwnerUserIdAndMemberEmailIgnoreCase(ownerUserId, cleanEmail);
        AppUser registeredMember = userRepository.findByEmail(cleanEmail).orElse(null);

        EmployerTeamMember member = existingOpt.orElseGet(() -> new EmployerTeamMember(
                ownerUserId,
                registeredMember != null ? registeredMember.getId() : null,
                cleanEmail,
                name != null && !name.isBlank() ? name.trim() : (registeredMember != null ? registeredMember.getFullName() : cleanEmail),
                normalizedRole
        ));

        member.setRole(normalizedRole);
        if (name != null && !name.isBlank()) {
            member.setMemberName(name.trim());
        }
        if ("REVOKED".equalsIgnoreCase(member.getStatus())) {
            member.setStatus("INVITED");
        }
        if (registeredMember != null) {
            member.setMemberUserId(registeredMember.getId());
        }

        member = teamRepository.save(member);

        if (registeredMember != null && notificationService != null) {
            notificationService.sendNotification(
                    registeredMember.getId(),
                    "Employer Team Invitation",
                    owner.getFullName() + " invited you as " + normalizedRole.replace("_", " ") + " on EthioBridge.",
                    "SYSTEM",
                    "/seeker-profile"
            );
        }
        if (auditLogService != null) {
            auditLogService.log(ownerUserId, "TEAM_INVITE", "EmployerTeamMember", member.getId().toString(),
                    "Invited " + cleanEmail + " as " + normalizedRole, null);
        }
        return toMap(member);
    }

    public Map<String, Object> acceptInvitation(UUID inviteId, AppUser memberUser) {
        EmployerTeamMember member = teamRepository.findById(inviteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        if (!member.getMemberEmail().equalsIgnoreCase(memberUser.getEmail())
                && !Objects.equals(member.getMemberUserId(), memberUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to accept this invitation");
        }
        if ("REVOKED".equalsIgnoreCase(member.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This team invitation has been revoked");
        }

        member.setMemberUserId(memberUser.getId());
        if (member.getMemberName() == null || member.getMemberName().isBlank()) {
            member.setMemberName(memberUser.getFullName());
        }
        member.setStatus("ACTIVE");
        member.setAcceptedAt(OffsetDateTime.now());
        member = teamRepository.save(member);

        if (auditLogService != null) {
            auditLogService.log(memberUser.getId(), "TEAM_ACCEPT", "EmployerTeamMember", member.getId().toString(),
                    "Accepted employer team seat for owner " + member.getOwnerUserId(), null);
        }
        return toMap(member);
    }

    public void revokeMember(UUID ownerUserId, UUID memberId) {
        EmployerTeamMember member = teamRepository.findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team member not found"));
        if (!member.getOwnerUserId().equals(ownerUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the workspace owner can remove team members");
        }
        member.setStatus("REVOKED");
        teamRepository.save(member);
        if (auditLogService != null) {
            auditLogService.log(ownerUserId, "TEAM_REVOKE", "EmployerTeamMember", member.getId().toString(),
                    "Revoked team access for " + member.getMemberEmail(), null);
        }
    }

    private Map<String, Object> toMap(EmployerTeamMember m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", m.getId());
        map.put("ownerUserId", m.getOwnerUserId());
        map.put("memberUserId", m.getMemberUserId());
        map.put("memberEmail", m.getMemberEmail());
        map.put("memberName", m.getMemberName());
        map.put("role", m.getRole());
        map.put("status", m.getStatus());
        map.put("invitedAt", m.getInvitedAt());
        map.put("acceptedAt", m.getAcceptedAt());
        return map;
    }
}
