package com.ethiobridge.service;

import com.ethiobridge.dto.ReviewDto;
import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.Contract;
import com.ethiobridge.entity.Listing;
import com.ethiobridge.entity.ProviderProfile;
import com.ethiobridge.entity.Review;
import com.ethiobridge.entity.ServiceBooking;
import com.ethiobridge.repository.AppUserRepository;
import com.ethiobridge.repository.ContractRepository;
import com.ethiobridge.repository.ListingRepository;
import com.ethiobridge.repository.ProviderProfileRepository;
import com.ethiobridge.repository.ReviewRepository;
import com.ethiobridge.repository.ServiceBookingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ListingRepository listingRepository;
    private final AppUserRepository appUserRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private ContractRepository contractRepository;
    private ServiceBookingRepository serviceBookingRepository;

    public ReviewService(ReviewRepository reviewRepository,
                         ListingRepository listingRepository,
                         AppUserRepository appUserRepository,
                         ProviderProfileRepository providerProfileRepository) {
        this.reviewRepository = reviewRepository;
        this.listingRepository = listingRepository;
        this.appUserRepository = appUserRepository;
        this.providerProfileRepository = providerProfileRepository;
    }

    @Autowired(required = false)
    public void setTransactionRepositories(ContractRepository contractRepository,
                                           ServiceBookingRepository serviceBookingRepository) {
        this.contractRepository = contractRepository;
        this.serviceBookingRepository = serviceBookingRepository;
    }

    public ReviewDto createReview(UUID reviewerUserId, UUID listingId, ReviewDto req) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (reviewRepository.findByListingIdAndReviewerUserId(listingId, reviewerUserId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this listing");
        }

        UUID targetReviewee = req.getRevieweeUserId() != null ? req.getRevieweeUserId() : listing.getOwnerUserId();
        if (reviewerUserId.equals(targetReviewee)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot submit a review for yourself");
        }

        if (contractRepository != null && !hasCompletedTransaction(reviewerUserId, targetReviewee, listingId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only users with a completed escrow contract or service booking on this engagement can leave a verified review");
        }

        Review review = new Review();
        review.setListing(listing);
        review.setReviewerUserId(reviewerUserId);
        review.setRevieweeUserId(targetReviewee);
        review.setRating(req.getRating() != null ? Math.min(5, Math.max(1, req.getRating())) : 5);
        review.setComment(req.getComment());

        Review saved = reviewRepository.save(review);
        return toReviewDto(saved);
    }

    public ReviewDto createContractReview(UUID reviewerUserId, UUID contractId, Integer rating, String comment) {
        if (contractRepository == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Contract verification unavailable");
        }
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"));

        boolean isSeeker = contract.getSeekerUserId().equals(reviewerUserId);
        boolean isProvider = contract.getProviderUserId().equals(reviewerUserId);
        if (!isSeeker && !isProvider) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only contract participants can submit a review");
        }
        if (!"COMPLETED".equalsIgnoreCase(contract.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contract must be completed before submitting a rating");
        }
        if (contract.getListingId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contract is not linked to a marketplace listing");
        }

        UUID revieweeId = isSeeker ? contract.getProviderUserId() : contract.getSeekerUserId();
        ReviewDto dto = new ReviewDto();
        dto.setRevieweeUserId(revieweeId);
        dto.setRating(rating != null ? Math.min(5, Math.max(1, rating)) : 5);
        dto.setComment(comment);
        return createReview(reviewerUserId, contract.getListingId(), dto);
    }

    private boolean hasCompletedTransaction(UUID userA, UUID userB, UUID listingId) {
        boolean completedContract = contractRepository.findUserContracts(userA).stream()
                .anyMatch(c -> "COMPLETED".equalsIgnoreCase(c.getStatus())
                        && ((userB.equals(c.getProviderUserId()) || userB.equals(c.getSeekerUserId()))
                        || (listingId != null && listingId.equals(c.getListingId()))));
        if (completedContract) {
            return true;
        }
        if (serviceBookingRepository != null) {
            return serviceBookingRepository.findUserBookings(userA).stream()
                    .anyMatch(b -> "COMPLETED".equalsIgnoreCase(b.getStatus())
                            && (userB.equals(b.getProviderUserId()) || userB.equals(b.getCustomerUserId())));
        }
        return false;
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> getReviewsForProvider(UUID providerProfileId) {
        ProviderProfile profile = providerProfileRepository.findById(providerProfileId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Provider not found"));

        return reviewRepository.findByRevieweeUserIdOrderByCreatedAtDesc(profile.getUserId()).stream()
                .map(this::toReviewDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> getReviewsForListing(UUID listingId) {
        return reviewRepository.findByListingIdOrderByCreatedAtDesc(listingId).stream()
                .map(this::toReviewDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getProviderRatingSummary(UUID providerProfileId) {
        return buildRatingSummary(getReviewsForProvider(providerProfileId));
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> getReviewsForUser(UUID userId) {
        return reviewRepository.findByRevieweeUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toReviewDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getUserRatingSummary(UUID userId) {
        return buildRatingSummary(getReviewsForUser(userId));
    }

    private java.util.Map<String, Object> buildRatingSummary(List<ReviewDto> reviews) {
        java.util.Map<String, Object> summary = new java.util.HashMap<>();
        summary.put("totalReviews", reviews.size());
        if (reviews.isEmpty()) {
            summary.put("averageRating", 0.0);
            summary.put("distribution", java.util.Map.of("5", 0, "4", 0, "3", 0, "2", 0, "1", 0));
        } else {
            double avg = reviews.stream().mapToInt(ReviewDto::getRating).average().orElse(0.0);
            summary.put("averageRating", Math.round(avg * 10.0) / 10.0);
            java.util.Map<String, Long> dist = reviews.stream()
                    .collect(java.util.stream.Collectors.groupingBy(r -> String.valueOf(r.getRating()), java.util.stream.Collectors.counting()));
            summary.put("distribution", dist);
        }
        return summary;
    }

    private ReviewDto toReviewDto(Review r) {
        String reviewerName = appUserRepository.findById(r.getReviewerUserId())
                .map(AppUser::getFullName)
                .orElse("Client");

        return new ReviewDto(
                r.getId(),
                r.getListing().getId(),
                r.getReviewerUserId(),
                reviewerName,
                r.getRevieweeUserId(),
                r.getRating(),
                r.getComment(),
                r.getCreatedAt()
        );
    }
}
