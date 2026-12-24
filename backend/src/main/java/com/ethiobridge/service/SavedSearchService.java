package com.ethiobridge.service;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.Listing;
import com.ethiobridge.entity.SavedSearch;
import com.ethiobridge.repository.AppUserRepository;
import com.ethiobridge.repository.SavedSearchRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class SavedSearchService {

    private final SavedSearchRepository savedSearchRepository;
    private final NotificationService notificationService;
    private final AppUserRepository appUserRepository;
    private final EmailService emailService;

    public SavedSearchService(
            SavedSearchRepository savedSearchRepository,
            NotificationService notificationService,
            AppUserRepository appUserRepository,
            EmailService emailService) {
        this.savedSearchRepository = savedSearchRepository;
        this.notificationService = notificationService;
        this.appUserRepository = appUserRepository;
        this.emailService = emailService;
    }

    public SavedSearch createSavedSearch(UUID userId, SavedSearch search) {
        search.setUserId(userId);
        if (search.getTitle() == null || search.getTitle().isBlank()) {
            String fallbackTitle = (search.getQueryText() != null && !search.getQueryText().isBlank())
                    ? search.getQueryText().trim()
                    : "All Opportunities";
            search.setTitle(fallbackTitle);
        }
        SavedSearch saved = savedSearchRepository.save(search);

        notificationService.sendNotification(
                userId,
                "Saved Search Alert Active",
                "You will receive notifications whenever new listings match \"" + saved.getTitle() + "\".",
                "SYSTEM",
                "/browse"
        );

        return saved;
    }

    @Transactional(readOnly = true)
    public List<SavedSearch> getUserSavedSearches(UUID userId) {
        return savedSearchRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public void deleteSavedSearch(UUID userId, UUID searchId) {
        SavedSearch s = savedSearchRepository.findById(searchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Saved search not found"));
        if (!s.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        savedSearchRepository.delete(s);
    }

    public void notifyMatchingUsers(Listing listing) {
        if (listing == null || listing.getId() == null) {
            return;
        }
        String title = listing.getTitle() != null ? listing.getTitle().toLowerCase(java.util.Locale.ROOT) : "";
        String desc = listing.getDescription() != null ? listing.getDescription().toLowerCase(java.util.Locale.ROOT) : "";
        String catName = listing.getServiceCategory() != null && listing.getServiceCategory().getName() != null
                ? listing.getServiceCategory().getName().toLowerCase(java.util.Locale.ROOT) : "";
        String locName = listing.getLocation() != null && listing.getLocation().getName() != null
                ? listing.getLocation().getName().toLowerCase(java.util.Locale.ROOT) : "";

        for (SavedSearch search : savedSearchRepository.findAll()) {
            if (search.getUserId() == null || search.getUserId().equals(listing.getOwnerUserId())) {
                continue;
            }
            boolean matches = true;
            if (search.getQueryText() != null && !search.getQueryText().isBlank()) {
                String q = search.getQueryText().trim().toLowerCase(java.util.Locale.ROOT);
                matches = title.contains(q) || desc.contains(q) || catName.contains(q) || locName.contains(q);
            }
            if (matches) {
                String alertName = search.getTitle() != null ? search.getTitle() : "Saved Alert";
                String listingPath = "/listings/" + listing.getId();
                notificationService.sendNotification(
                        search.getUserId(),
                        "New Match: " + alertName,
                        listing.getTitle() + " matches your saved alert.",
                        "SYSTEM",
                        listingPath
                );
                appUserRepository.findById(search.getUserId()).ifPresent(u -> {
                    if (u.getEmail() != null && !u.getEmail().isBlank()) {
                        emailService.sendSavedSearchAlertEmail(
                                u.getEmail(),
                                u.getFullName(),
                                alertName,
                                listing.getTitle(),
                                "https://ethiobridge.onrender.com" + listingPath
                        );
                    }
                });
            }
        }
    }
}
