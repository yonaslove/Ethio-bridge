package com.ethiobridge.controller;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.service.CvParserService;
import com.ethiobridge.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/cv")
public class CvParserController {

    private final CvParserService cvParserService;
    private final UserService userService;

    public CvParserController(CvParserService cvParserService, UserService userService) {
        this.cvParserService = cvParserService;
        this.userService = userService;
    }

    @PostMapping("/parse-text")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> parseText(
            @RequestBody Map<String, String> body,
            Authentication auth) {
        AppUser currentUser = (auth != null) ? userService.getOrCreateCurrentUser(auth) : null;
        String text = body.getOrDefault("text", "");
        return ResponseEntity.ok(cvParserService.parseCvText(text, null, currentUser));
    }

    @PostMapping("/parse-file")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> parseFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "jobDescription", required = false) String jobDescription,
            Authentication auth) {
        try {
            AppUser currentUser = (auth != null) ? userService.getOrCreateCurrentUser(auth) : null;
            byte[] fileBytes = file.getBytes();
            Map<String, Object> result = cvParserService.parseCvFile(fileBytes, file.getOriginalFilename(), jobDescription, currentUser);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Could not parse document: " + e.getMessage()));
        }
    }
}
