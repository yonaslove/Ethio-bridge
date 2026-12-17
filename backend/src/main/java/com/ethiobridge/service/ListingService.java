package com.ethiobridge.service;

import com.ethiobridge.dto.*;
import com.ethiobridge.entity.*;
import com.ethiobridge.model.ListingStatus;
import com.ethiobridge.model.ListingType;
import com.ethiobridge.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.*;

@Service
@Transactional
public class ListingService {

    private final ListingRepository listingRepository;
    private final ListingSkillRepository listingSkillRepository;
    private final SkillRepository skillRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final LocationRepository locationRepository;
    private final AppUserRepository appUserRepository;
    private final ScamDetectionService scamDetectionService;

    public ListingService(ListingRepository listingRepository,
                          ListingSkillRepository listingSkillRepository,
                          SkillRepository skillRepository,
                          ServiceCategoryRepository serviceCategoryRepository,
                          LocationRepository locationRepository,
                          AppUserRepository appUserRepository,
                          ScamDetectionService scamDetectionService) {
        this.listingRepository = listingRepository;
        this.listingSkillRepository = listingSkillRepository;
        this.skillRepository = skillRepository;
        this.serviceCategoryRepository = serviceCategoryRepository;
        this.locationRepository = locationRepository;
        this.appUserRepository = appUserRepository;
        this.scamDetectionService = scamDetectionService;
    }

    public ListingDto createListing(UUID ownerUserId, CreateListingRequest req) {
        Listing listing = new Listing();
        listing.setOwnerUserId(ownerUserId);
        listing.setListingType(req.getListingType());
        listing.setTitle(req.getTitle());
        listing.setDescription(req.getDescription());
        listing.setRemote(req.isRemote());
        listing.setBudgetMin(req.getBudgetMin());
        listing.setBudgetMax(req.getBudgetMax());
        listing.setCurrency(req.getCurrency() != null ? req.getCurrency() : "ETB");
        listing.setAvailabilityRequired(req.getAvailabilityRequired());
        listing.setSeniority(req.getSeniority());
        listing.setStatus(ListingStatus.DRAFT);

        if (req.getServiceCategoryId() != null) {
            ServiceCategory cat = serviceCategoryRepository.findById(req.getServiceCategoryId()).orElse(null);
            listing.setServiceCategory(cat);
        } else if (req.getCustomCategoryName() != null && !req.getCustomCategoryName().isBlank()) {
            String appType = req.getListingType() != null ? req.getListingType().name() : "ANY";
            listing.setServiceCategory(ReferenceDataService.resolveOrCreateCategory(req.getCustomCategoryName(), appType, serviceCategoryRepository));
        }

        if (req.getLocationId() != null) {
            Location loc = locationRepository.findById(req.getLocationId()).orElse(null);
            listing.setLocation(loc);
        } else if (req.getCustomLocationName() != null && !req.getCustomLocationName().isBlank()) {
            listing.setLocation(ReferenceDataService.resolveOrCreateLocation(req.getCustomLocationName(), req.getCustomLocationRegion(), locationRepository));
        }

        Listing saved = listingRepository.save(listing);

        if (req.getSkills() != null && !req.getSkills().isEmpty()) {
            attachListingSkills(saved, req.getSkills());
            saved = listingRepository.save(saved);
        }

        try {
            scamDetectionService.scanListing(ownerUserId, saved.getId(), saved.getTitle(), saved.getDescription());
        } catch (Exception e) {
            // Scanner failures should not block listing creation
        }

        return toListingDto(saved);
    }

    public ListingDto updateListing(UUID userId, UUID listingId, CreateListingRequest req) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (!listing.getOwnerUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this listing");
        }

        listing.setListingType(req.getListingType());
        listing.setTitle(req.getTitle());
        listing.setDescription(req.getDescription());
        listing.setRemote(req.isRemote());
        listing.setBudgetMin(req.getBudgetMin());
        listing.setBudgetMax(req.getBudgetMax());
        listing.setCurrency(req.getCurrency() != null ? req.getCurrency() : "ETB");
        listing.setAvailabilityRequired(req.getAvailabilityRequired());
        listing.setSeniority(req.getSeniority());

        if (req.getServiceCategoryId() != null) {
            ServiceCategory cat = serviceCategoryRepository.findById(req.getServiceCategoryId()).orElse(null);
            listing.setServiceCategory(cat);
        } else if (req.getCustomCategoryName() != null && !req.getCustomCategoryName().isBlank()) {
            String appType = req.getListingType() != null ? req.getListingType().name() : "ANY";
            listing.setServiceCategory(ReferenceDataService.resolveOrCreateCategory(req.getCustomCategoryName(), appType, serviceCategoryRepository));
        }

        if (req.getLocationId() != null) {
            Location loc = locationRepository.findById(req.getLocationId()).orElse(null);
            listing.setLocation(loc);
        } else if (req.getCustomLocationName() != null && !req.getCustomLocationName().isBlank()) {
            listing.setLocation(ReferenceDataService.resolveOrCreateLocation(req.getCustomLocationName(), req.getCustomLocationRegion(), locationRepository));
        }

        listing.getSkills().clear();

        if (req.getSkills() != null) {
            attachListingSkills(listing, req.getSkills());
        }

        Listing updated = listingRepository.save(listing);

        try {
            scamDetectionService.scanListing(userId, updated.getId(), updated.getTitle(), updated.getDescription());
        } catch (Exception e) {
            // Scanner failures should not block listing update
        }

        return toListingDto(updated);
    }

    private void attachListingSkills(Listing listing, List<ListingSkillInputDto> skills) {
        Set<Long> seenSkillIds = new HashSet<>();
        for (ListingSkillInputDto sDto : skills) {
            Skill skill = null;
            if (sDto.getSkillId() != null) {
                skill = skillRepository.findById(sDto.getSkillId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill not found: " + sDto.getSkillId()));
            } else if (sDto.getCustomSkillName() != null && !sDto.getCustomSkillName().isBlank()) {
                skill = ReferenceDataService.resolveOrCreateSkill(sDto.getCustomSkillName(), com.ethiobridge.model.SkillCategory.OTHER, skillRepository);
            }
            if (skill != null && seenSkillIds.add(skill.getId())) {
                ListingSkill ls = new ListingSkill(listing, skill, sDto.getRequirement(), sDto.getWeight());
                listing.getSkills().add(ls);
            }
        }
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private SavedSearchService savedSearchService;

    public ListingDto publishListing(UUID userId, UUID listingId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (!listing.getOwnerUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this listing");
        }

        listing.setStatus(ListingStatus.OPEN);
        listing.setPublishedAt(OffsetDateTime.now());
        Listing updated = listingRepository.save(listing);
        if (savedSearchService != null) {
            try {
                savedSearchService.notifyMatchingUsers(updated);
            } catch (Exception ignored) {
            }
        }
        return toListingDto(updated);
    }

    public ListingDto closeListing(UUID userId, UUID listingId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (!listing.getOwnerUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this listing");
        }

        listing.setStatus(ListingStatus.CLOSED);
        Listing updated = listingRepository.save(listing);
        return toListingDto(updated);
    }

    public void deleteListing(UUID userId, UUID listingId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (!listing.getOwnerUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this listing");
        }

        if (listing.getStatus() == ListingStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot delete an OPEN listing. Please close it first.");
        }

        listingRepository.delete(listing);
    }

    @Transactional(readOnly = true)
    public ListingDto getListing(UUID id) {
        Listing listing = listingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        return toListingDto(listing);
    }

    @Transactional
    public List<ListingDto> getMyListings(UUID ownerUserId) {
        try {
            listingRepository.expireOldFeaturedListings(OffsetDateTime.now());
        } catch (Exception ignored) {}
        return listingRepository.findByOwnerUserIdOrderByCreatedAtDesc(ownerUserId).stream()
                .map(this::toListingDto)
                .toList();
    }

    @Transactional
    public PagedResponse<ListingDto> browseListings(ListingType type, ListingStatus status, Long categoryId, Long locationId, String q, Pageable pageable) {
        try {
            listingRepository.expireOldFeaturedListings(OffsetDateTime.now());
        } catch (Exception ignored) {}
        Specification<Listing> spec = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else {
                predicates.add(cb.equal(root.get("status"), ListingStatus.OPEN));
            }

            if (type != null) {
                predicates.add(cb.equal(root.get("listingType"), type));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("serviceCategory").get("id"), categoryId));
            }
            if (locationId != null) {
                predicates.add(cb.equal(root.get("location").get("id"), locationId));
            }
            if (q != null && !q.isBlank()) {
                String search = "%" + q.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), search),
                        cb.like(cb.lower(root.get("description")), search)
                ));
            }

            if (query != null && Long.class != query.getResultType() && long.class != query.getResultType()) {
                query.orderBy(cb.desc(root.get("isFeatured")), cb.desc(root.get("createdAt")));
            }

            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        Page<Listing> page = listingRepository.findAll(spec, pageable);
        List<ListingDto> dtos = page.getContent().stream()
                .map(this::toListingDto)
                .toList();

        return new PagedResponse<>(dtos, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public ListingDto toListingDto(Listing l) {
        ListingDto dto = new ListingDto();
        dto.setId(l.getId());
        dto.setOwnerUserId(l.getOwnerUserId());
        dto.setListingType(l.getListingType());
        dto.setTitle(l.getTitle());
        dto.setDescription(l.getDescription());
        dto.setRemote(l.isRemote());
        dto.setBudgetMin(l.getBudgetMin());
        dto.setBudgetMax(l.getBudgetMax());
        dto.setCurrency(l.getCurrency());
        dto.setAvailabilityRequired(l.getAvailabilityRequired());
        dto.setSeniority(l.getSeniority());
        dto.setStatus(l.getStatus());

        boolean featured = l.isFeatured();
        if (featured && l.getFeaturedUntil() != null && l.getFeaturedUntil().isBefore(OffsetDateTime.now())) {
            featured = false;
        }
        dto.setFeatured(featured);
        dto.setFeaturedUntil(l.getFeaturedUntil());
        dto.setPublishedAt(l.getPublishedAt());
        dto.setCreatedAt(l.getCreatedAt());

        if (l.getServiceCategory() != null) {
            dto.setServiceCategoryId(l.getServiceCategory().getId());
            dto.setServiceCategoryName(l.getServiceCategory().getName());
        }

        if (l.getLocation() != null) {
            dto.setLocationId(l.getLocation().getId());
            dto.setLocationName(l.getLocation().getName());
        }

        appUserRepository.findById(l.getOwnerUserId()).ifPresent(user -> {
            dto.setOwnerName(user.getFullName());
        });

        if (l.getSkills() != null) {
            List<ListingSkillDto> skills = l.getSkills().stream()
                    .map(ls -> new ListingSkillDto(
                            ls.getSkill().getId(),
                            ls.getSkill().getName(),
                            ls.getSkill().getSlug(),
                            ls.getRequirement(),
                            ls.getWeight()
                    ))
                    .toList();
            dto.setSkills(skills);
        }

        return dto;
    }
}
