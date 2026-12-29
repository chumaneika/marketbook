package org.magasbook.review.service.persistence;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.magasbook.review.dto.response.ProductRatingResponse;
import org.magasbook.review.exception.ResourceNotFoundException;
import org.magasbook.review.exception.ReviewAlreadyExistsException;
import org.magasbook.review.model.ReviewEntity;
import org.magasbook.review.repository.PurchaseRepository;
import org.magasbook.review.repository.ReviewRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
        try {
            return reviewRepository.saveAndFlush(review);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "reviews_author_product_key".equals(violation.getConstraintName())) {
                throw new ReviewAlreadyExistsException(exception);
            }
            throw exception;
        }
    }

    public ReviewEntity getReview(UUID reviewId) {
        return reviewRepository.findByUuid(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }

    public ReviewEntity getReviewForUpdate(UUID reviewId) {
        return reviewRepository.findForUpdateByUuid(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }

    public Page<ReviewEntity> getProductReviews(UUID productId, Pageable pageable) {
        return reviewRepository.findByProductUuidOrderByIdDesc(productId, pageable);
    }

    public Page<ReviewEntity> getAuthorReviews(UUID authorId, Pageable pageable) {
        return reviewRepository.findByUserUuidOrderByIdDesc(authorId, pageable);
    }

    public ProductRatingResponse getProductRating(UUID productId) {
        return reviewRepository.getProductRating(productId);
    }

    public void deleteReview(ReviewEntity review) {
        reviewRepository.delete(review);
    }

    public void saveReport(ReviewEntity review, UUID reporterId, String reason) {
        reviewRepository.saveReport(review.getId(), reporterId, reason);
    }

    public boolean hasPurchasedProduct(UUID buyerId, UUID productId) {
        return purchaseRepository.hasPurchasedProduct(buyerId, productId);
    }

    public void recordPurchase(UUID orderId, UUID buyerId, List<UUID> productIds) {
        purchaseRepository.insertPurchasedProducts(orderId, buyerId, productIds);
    }
}
