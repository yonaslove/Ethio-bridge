package com.ethiobridge.controller;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.service.EmployerTeamService;
import com.ethiobridge.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/team")
@PreAuthorize("isAuthenticated()")
public class EmployerTeamController {

    private final EmployerTeamService teamService;
    private final UserService userService;

    public EmployerTeamController(EmployerTeamService teamService, UserService userService) {
        this.teamService = teamService;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getMyTeam(Authentication auth) {
        AppUser owner = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(teamService.getTeamMembers(owner.getId()));
    }

    @GetMapping("/memberships")
    public ResponseEntity<List<Map<String, Object>>> getMyMemberships(Authentication auth) {
        AppUser user = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(teamService.getMyTeamMemberships(user));
    }

    @PostMapping("/invite")
    public ResponseEntity<Map<String, Object>> inviteMember(@RequestBody Map<String, String> body, Authentication auth) {
        AppUser owner = userService.getOrCreateCurrentUser(auth);
        Map<String, Object> created = teamService.inviteMember(
                owner.getId(),
                body.get("email"),
                body.get("name"),
                body.get("role")
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/invitations/{id}/accept")
    public ResponseEntity<Map<String, Object>> acceptInvitation(@PathVariable UUID id, Authentication auth) {
        AppUser member = userService.getOrCreateCurrentUser(auth);
        return ResponseEntity.ok(teamService.acceptInvitation(id, member));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> revokeMember(@PathVariable UUID id, Authentication auth) {
        AppUser owner = userService.getOrCreateCurrentUser(auth);
        teamService.revokeMember(owner.getId(), id);
        return ResponseEntity.ok(Map.of("message", "Team member access revoked"));
    }
}
