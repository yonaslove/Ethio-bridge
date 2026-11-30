package com.ethiobridge.repository;

import com.ethiobridge.entity.Listing;
import com.ethiobridge.model.ListingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ListingRepository extends JpaRepository<Listing, UUID>, JpaSpecificationExecutor<Listing> {
    List<Listing> findByOwnerUserIdOrderByCreatedAtDesc(UUID ownerUserId);
    Page<Listing> findByStatus(ListingStatus status, Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE Listing l SET l.isFeatured = false WHERE l.isFeatured = true AND l.featuredUntil IS NOT NULL AND l.featuredUntil < :now")
    int expireOldFeaturedListings(@Param("now") OffsetDateTime now);
}
