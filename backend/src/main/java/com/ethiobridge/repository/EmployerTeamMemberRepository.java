package com.ethiobridge.repository;

import com.ethiobridge.entity.EmployerTeamMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployerTeamMemberRepository extends JpaRepository<EmployerTeamMember, UUID> {
    List<EmployerTeamMember> findByOwnerUserIdOrderByInvitedAtDesc(UUID ownerUserId);
    List<EmployerTeamMember> findByMemberEmailIgnoreCaseOrderByInvitedAtDesc(String memberEmail);
    List<EmployerTeamMember> findByMemberUserIdOrderByInvitedAtDesc(UUID memberUserId);
    Optional<EmployerTeamMember> findByOwnerUserIdAndMemberEmailIgnoreCase(UUID ownerUserId, String memberEmail);
}
