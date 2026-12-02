package com.ethiobridge.dto;

import java.util.UUID;

public class SeekerProfileDto {
    private UUID id;
    private UUID userId;
    private String fullName;
    private String email;
    private String headline;
    private String bio;
    private Long locationId;
    private String locationName;
    private String customLocationName;
    private String customLocationRegion;
    @com.fasterxml.jackson.annotation.JsonProperty("isVerified")
    private boolean isVerified;

    public SeekerProfileDto() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public Long getLocationId() { return locationId; }
    public void setLocationId(Long locationId) { this.locationId = locationId; }

    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }

    public String getCustomLocationName() { return customLocationName; }
    public void setCustomLocationName(String customLocationName) { this.customLocationName = customLocationName; }

    public String getCustomLocationRegion() { return customLocationRegion; }
    public void setCustomLocationRegion(String customLocationRegion) { this.customLocationRegion = customLocationRegion; }

    @com.fasterxml.jackson.annotation.JsonProperty("isVerified")
    public boolean isVerified() { return isVerified; }
    public void setVerified(boolean verified) { isVerified = verified; }
}
