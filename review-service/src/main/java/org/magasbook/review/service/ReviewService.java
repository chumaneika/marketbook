package org.magasbook.review.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.review.client.ProductClient;
import org.magasbook.review.dto.request.CreateReviewRequest;
import org.magasbook.review.dto.request.ReportReviewRequest;
import org.magasbook.review.dto.request.UpdateReviewRequest;
import org.magasbook.review.dto.response.ProductRatingResponse;
import org.magasbook.review.dto.response.ReviewResponse;
import org.magasbook.review.mapper.ReviewMapper;
import org.magasbook.review.model.ReviewEntity;
import org.magasbook.review.service.persistence.ReviewPersistenceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewPersistenceService reviewPersistenceService;
    private final PurchaseService purchaseService;
    private final ProductClient productClient;
    private final ReviewMapper reviewMapper;

    public ReviewResponse createReview(UUID authorId, String token, CreateReviewRequest request) {
        if (!purchaseService.hasPurchasedProduct(authorId, request.productId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only buyers can review this product");
        }
        productClient.requireProduct(request.productId(), token);
        ReviewEntity review = reviewMapper.toEntity(request, authorId);
        return reviewMapper.toResponse(reviewPersistenceService.saveReview(review));
    }

    @Transactional(readOnly = true)
    public ReviewResponse getReview(UUID reviewId) {
        return reviewMapper.toResponse(reviewPersistenceService.getReview(reviewId));
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getProductReviews(UUID productId, Pageable pageable) {
        return reviewPersistenceService.getProductReviews(productId, pageable).map(reviewMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getMyReviews(UUID authorId, Pageable pageable) {
        return reviewPersistenceService.getAuthorReviews(authorId, pageable).map(reviewMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductRatingResponse getProductRating(UUID productId) {
        return reviewPersistenceService.getProductRating(productId);
    }

    @Transactional
    public void updateReview(UUID authorId, UpdateReviewRequest request) {
        ReviewEntity review = reviewPersistenceService.getReviewForUpdate(request.id());
        requireAuthor(authorId, review);
        reviewMapper.update(request, review);
    }

    @Transactional
    public void deleteReview(UUID authorId, UUID reviewId) {
        ReviewEntity review = reviewPersistenceService.getReviewForUpdate(reviewId);
        requireAuthor(authorId, review);
        reviewPersistenceService.deleteReview(review);
    }

    @Transactional
    public void reportReview(UUID reporterId, UUID reviewId, ReportReviewRequest request) {
        ReviewEntity review = reviewPersistenceService.getReviewForUpdate(reviewId);
        if (reporterId.equals(review.getUserUuid())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot report your own review");
        }
        reviewPersistenceService.saveReport(review, reporterId, request.reason().strip());
    }

    private static void requireAuthor(UUID authorId, ReviewEntity review) {
        if (!authorId.equals(review.getUserUuid())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the author can change this review");
        }
    }
}
