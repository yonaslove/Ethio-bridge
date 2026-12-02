package com.ethiobridge.service;

import com.ethiobridge.dto.CreateListingRequest;
import com.ethiobridge.dto.ListingDto;
import com.ethiobridge.dto.ListingSkillInputDto;
import com.ethiobridge.entity.Location;
import com.ethiobridge.entity.ServiceCategory;
import com.ethiobridge.entity.Skill;
import com.ethiobridge.model.ListingType;
import com.ethiobridge.model.RequirementType;
import com.ethiobridge.model.SkillCategory;
import com.ethiobridge.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReferenceDataAndCustomListingTest {

    @Mock private ListingRepository listingRepository;
    @Mock private ListingSkillRepository listingSkillRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private ServiceCategoryRepository serviceCategoryRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private AppUserRepository appUserRepository;
    @Mock private ScamDetectionService scamDetectionService;

    @InjectMocks
    private ListingService listingService;

    @Test
    void createListing_withCustomOtherCategoryLocationAvailabilityAndSkill_persistsAll() {
        UUID ownerId = UUID.randomUUID();
        CreateListingRequest req = new CreateListingRequest();
        req.setListingType(ListingType.LOCAL_SERVICE_REQUEST);
        req.setTitle("Solar Inverter Setup");
        req.setDescription("Install 5kW rooftop solar system");
        req.setCustomCategoryName("Solar Energy Installation");
        req.setCustomLocationName("Bishoftu");
        req.setCustomLocationRegion("Oromia");
        req.setAvailabilityRequired("Weekends & Evenings Only");
        ListingSkillInputDto customSkill = new ListingSkillInputDto();
        customSkill.setCustomSkillName("Photovoltaic Sizing");
        customSkill.setRequirement(RequirementType.REQUIRED);
        customSkill.setWeight(BigDecimal.ONE);
        req.setSkills(List.of(customSkill));

        when(serviceCategoryRepository.findAll()).thenReturn(List.of());
        when(serviceCategoryRepository.findBySlug("solar-energy-installation")).thenReturn(Optional.empty());
        when(serviceCategoryRepository.save(any(ServiceCategory.class))).thenAnswer(inv -> {
            ServiceCategory c = inv.getArgument(0);
            c.setId(99L);
            return c;
        });

        when(locationRepository.findFirstByNameIgnoreCase("Bishoftu")).thenReturn(Optional.empty());
        when(locationRepository.save(any(Location.class))).thenAnswer(inv -> {
            Location l = inv.getArgument(0);
            l.setId(88L);
            return l;
        });

        when(skillRepository.findFirstByNameIgnoreCase("Photovoltaic Sizing")).thenReturn(Optional.empty());
        when(skillRepository.findBySlug("photovoltaic-sizing")).thenReturn(Optional.empty());
        when(skillRepository.save(any(Skill.class))).thenAnswer(inv -> {
            Skill s = inv.getArgument(0);
            s.setId(77L);
            return s;
        });

        when(listingRepository.save(any())).thenAnswer(inv -> {
            com.ethiobridge.entity.Listing l = inv.getArgument(0);
            if (l.getId() == null) l.setId(UUID.randomUUID());
            return l;
        });
        when(appUserRepository.findById(ownerId)).thenReturn(Optional.empty());

        ListingDto created = listingService.createListing(ownerId, req);

        assertEquals(99L, created.getServiceCategoryId());
        assertEquals("Solar Energy Installation", created.getServiceCategoryName());
        assertEquals(88L, created.getLocationId());
        assertEquals("Bishoftu", created.getLocationName());
        assertEquals("Weekends & Evenings Only", created.getAvailabilityRequired());
        assertEquals(1, created.getSkills().size());
        assertEquals("Photovoltaic Sizing", created.getSkills().get(0).getSkillName());

        verify(skillRepository).save(argThat(s -> s.getCategory() == SkillCategory.OTHER && "Photovoltaic Sizing".equals(s.getName())));
    }
}
