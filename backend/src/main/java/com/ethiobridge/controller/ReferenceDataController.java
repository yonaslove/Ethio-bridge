package com.ethiobridge.controller;

import com.ethiobridge.dto.LocationDto;
import com.ethiobridge.dto.ServiceCategoryDto;
import com.ethiobridge.dto.SkillDto;
import com.ethiobridge.service.ReferenceDataService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ReferenceDataController {

    private final ReferenceDataService referenceDataService;

    public ReferenceDataController(ReferenceDataService referenceDataService) {
        this.referenceDataService = referenceDataService;
    }

    @GetMapping("/skills")
    public List<SkillDto> getSkills(@RequestParam(required = false) String query) {
        return referenceDataService.searchSkills(query);
    }

    @PostMapping("/skills/custom")
    @PreAuthorize("isAuthenticated()")
    public SkillDto createCustomSkill(@RequestBody Map<String, String> body) {
        String name = body != null ? body.get("name") : null;
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill name is required");
        }
        return referenceDataService.createOrGetSkill(name, body.get("category"));
    }

    @GetMapping("/categories")
    public List<ServiceCategoryDto> getCategories(@RequestParam(required = false) String type) {
        return referenceDataService.getCategories(type);
    }

    @PostMapping("/categories/custom")
    @PreAuthorize("isAuthenticated()")
    public ServiceCategoryDto createCustomCategory(@RequestBody Map<String, String> body) {
        String name = body != null ? body.get("name") : null;
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category name is required");
        }
        return referenceDataService.createOrGetCategory(name, body.get("applicableType"));
    }

    @GetMapping("/locations")
    public List<LocationDto> getLocations(@RequestParam(required = false) String query) {
        return referenceDataService.searchLocations(query);
    }

    @PostMapping("/locations/custom")
    @PreAuthorize("isAuthenticated()")
    public LocationDto createCustomLocation(@RequestBody Map<String, String> body) {
        String name = body != null ? body.get("name") : null;
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Location name is required");
        }
        return referenceDataService.createOrGetLocation(name, body.get("region"));
    }
}
