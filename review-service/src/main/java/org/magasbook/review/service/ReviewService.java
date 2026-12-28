package org.magasbook.review.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.review.client.ProductClient;
import org.magasbook.review.dto.request.CreateReviewRequest;
import org.magasbook.review.dto.request.UpdateReviewRequest;
import org.magasbook.review.dto.response.ReviewResponse;
import org.magasbook.review.mapper.ReviewMapper;
import org.magasbook.review.model.ReviewEntity;
import org.magasbook.review.service.persistence.ReviewPersistenceService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewPersistenceService reviewPersistenceService;
    private final ProductClient productClient;
    private final ReviewMapper reviewMapper;

    public ReviewResponse createReview(UUID authorId, String token, CreateReviewRequest request) {
        productClient.requireProduct(request.productId(), token);
        ReviewEntity review = reviewMapper.toEntity(request, authorId);
        return reviewMapper.toResponse(reviewPersistenceService.saveReview(review));
    }

    @Transactional(readOnly = true)
    public ReviewResponse getReview(UUID reviewId) {
        return reviewMapper.toResponse(reviewPersistenceService.getReview(reviewId));
    }

    @Transactional
    public void updateReview(UUID authorId, UpdateReviewRequest request) {
        ReviewEntity review = reviewPersistenceService.getReview(request.id());
        if (!authorId.equals(review.getUserUuid())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the review author can edit it");
        }
        reviewMapper.update(request, review);
    }
}
