package org.magasbook.review.service.persistence;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.review.exception.ResourceNotFoundException;
import org.magasbook.review.model.ReviewEntity;
import org.magasbook.review.repository.PurchaseRepository;
import org.magasbook.review.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ReviewPersistenceService {
    private final ReviewRepository reviewRepository;
    private final PurchaseRepository purchaseRepository;

    @Transactional
    public ReviewEntity saveReview(ReviewEntity review) {
        return reviewRepository.save(review);
    }

    public ReviewEntity getReview(UUID reviewId) {
        return reviewRepository.findByUuid(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }

    public void recordPurchase(UUID orderId, UUID buyerId, List<UUID> productIds) {
        purchaseRepository.insertPurchasedProducts(orderId, buyerId, productIds);
    }
}
