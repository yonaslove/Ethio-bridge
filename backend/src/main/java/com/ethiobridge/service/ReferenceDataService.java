package com.ethiobridge.service;

import com.ethiobridge.dto.LocationDto;
import com.ethiobridge.dto.ServiceCategoryDto;
import com.ethiobridge.dto.SkillDto;
import com.ethiobridge.entity.Location;
import com.ethiobridge.entity.ServiceCategory;
import com.ethiobridge.entity.Skill;
import com.ethiobridge.model.SkillCategory;
import com.ethiobridge.repository.LocationRepository;
import com.ethiobridge.repository.ServiceCategoryRepository;
import com.ethiobridge.repository.SkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ReferenceDataService {

    private final SkillRepository skillRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final LocationRepository locationRepository;

    public ReferenceDataService(SkillRepository skillRepository,
                                  ServiceCategoryRepository serviceCategoryRepository,
                                  LocationRepository locationRepository) {
        this.skillRepository = skillRepository;
        this.serviceCategoryRepository = serviceCategoryRepository;
        this.locationRepository = locationRepository;
    }

    public List<SkillDto> searchSkills(String query) {
        List<Skill> skills;
        if (query != null && !query.isBlank()) {
            skills = skillRepository.findByIsActiveTrueAndNameContainingIgnoreCase(query.trim());
        } else {
            skills = skillRepository.findByIsActiveTrue();
        }
        return skills.stream()
                .map(s -> new SkillDto(s.getId(), s.getSlug(), s.getName(), s.getCategory().name(), s.isActive()))
                .toList();
    }

    public List<ServiceCategoryDto> getCategories(String type) {
        List<ServiceCategory> categories;
        if (type != null && !type.isBlank()) {
            categories = serviceCategoryRepository.findByApplicableTypeIn(List.of(type.trim().toUpperCase(), "ANY"));
        } else {
            categories = serviceCategoryRepository.findAll();
        }
        return categories.stream()
                .map(c -> new ServiceCategoryDto(c.getId(), c.getSlug(), c.getName(), c.getApplicableType(), c.getParentId()))
                .toList();
    }

    public List<LocationDto> searchLocations(String query) {
        List<Location> locations;
        if (query != null && !query.isBlank()) {
            String q = query.trim();
            locations = locationRepository.findByNameContainingIgnoreCaseOrRegionContainingIgnoreCase(q, q);
        } else {
            locations = locationRepository.findAll();
        }
        return locations.stream()
                .map(l -> new LocationDto(l.getId(), l.getName(), l.getRegion(), l.getCountry(), l.getLatitude(), l.getLongitude()))
                .toList();
    }

    @Transactional
    public ServiceCategoryDto createOrGetCategory(String rawName, String applicableType) {
        ServiceCategory cat = resolveOrCreateCategory(rawName, applicableType, serviceCategoryRepository);
        return new ServiceCategoryDto(cat.getId(), cat.getSlug(), cat.getName(), cat.getApplicableType(), cat.getParentId());
    }

    @Transactional
    public LocationDto createOrGetLocation(String rawName, String rawRegion) {
        Location loc = resolveOrCreateLocation(rawName, rawRegion, locationRepository);
        return new LocationDto(loc.getId(), loc.getName(), loc.getRegion(), loc.getCountry(), loc.getLatitude(), loc.getLongitude());
    }

    @Transactional
    public SkillDto createOrGetSkill(String rawName, String categoryStr) {
        SkillCategory cat = SkillCategory.OTHER;
        if (categoryStr != null && !categoryStr.isBlank()) {
            try {
                cat = SkillCategory.valueOf(categoryStr.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {}
        }
        Skill skill = resolveOrCreateSkill(rawName, cat, skillRepository);
        return new SkillDto(skill.getId(), skill.getSlug(), skill.getName(), skill.getCategory().name(), skill.isActive());
    }

    public static ServiceCategory resolveOrCreateCategory(String rawName, String applicableType, ServiceCategoryRepository repo) {
        String name = rawName != null ? rawName.trim() : "";
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Custom category name must not be empty");
        }
        for (ServiceCategory existing : repo.findAll()) {
            if (existing.getName() != null && existing.getName().trim().equalsIgnoreCase(name)) {
                return existing;
            }
        }
        String baseSlug = toSlug(name, "category");
        String slug = repo.findBySlug(baseSlug).isPresent()
                ? baseSlug + "-" + UUID.randomUUID().toString().substring(0, 6)
                : baseSlug;
        String appType = "ANY";
        if (applicableType != null) {
            String upper = applicableType.trim().toUpperCase(Locale.ROOT);
            if (List.of("JOB", "FREELANCE_PROJECT", "LOCAL_SERVICE_REQUEST", "ANY").contains(upper)) {
                appType = upper;
            }
        }
        ServiceCategory created = new ServiceCategory();
        created.setName(name);
        created.setSlug(slug);
        created.setApplicableType(appType);
        return repo.save(created);
    }

    public static Location resolveOrCreateLocation(String rawName, String rawRegion, LocationRepository repo) {
        String name = rawName != null ? rawName.trim() : "";
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Custom location name must not be empty");
        }
        return repo.findFirstByNameIgnoreCase(name).orElseGet(() -> {
            Location loc = new Location();
            loc.setName(name);
            loc.setRegion(rawRegion != null && !rawRegion.isBlank() ? rawRegion.trim() : "Ethiopia");
            loc.setCountry("ET");
            return repo.save(loc);
        });
    }

    public static Skill resolveOrCreateSkill(String rawName, SkillCategory category, SkillRepository repo) {
        String name = rawName != null ? rawName.trim() : "";
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Custom skill name must not be empty");
        }
        return repo.findFirstByNameIgnoreCase(name).orElseGet(() -> {
            String baseSlug = toSlug(name, "skill");
            String slug = repo.findBySlug(baseSlug).isPresent()
                    ? baseSlug + "-" + UUID.randomUUID().toString().substring(0, 6)
                    : baseSlug;
            Skill sk = new Skill();
            sk.setName(name);
            sk.setSlug(slug);
            sk.setCategory(category != null ? category : SkillCategory.OTHER);
            sk.setActive(true);
            return repo.save(sk);
        });
    }

    private static String toSlug(String raw, String fallbackPrefix) {
        String s = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return s.isEmpty() ? fallbackPrefix + "-" + UUID.randomUUID().toString().substring(0, 8) : s;
    }
}
