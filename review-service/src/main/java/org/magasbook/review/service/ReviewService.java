package org.magasbook.review.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.review.client.ProductClient;
import org.magasbook.review.dto.request.CreateReviewRequest;
import org.magasbook.review.dto.request.UpdateReviewRequest;
import org.magasbook.review.dto.response.ReviewResponse;
import org.magasbook.review.exception.ResourceNotFoundException;
import org.magasbook.review.mapper.ReviewMapper;
import org.magasbook.review.model.ReviewEntity;
import org.magasbook.review.repository.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviews;
    private final ProductClient products;
    private final ReviewMapper mapper;

    public ReviewResponse createReview(UUID owner, String token, CreateReviewRequest request) {
        products.requireProduct(request.productId(), token);
        return mapper.toResponse(reviews.save(mapper.toEntity(request, owner)));
    }

    @Transactional(readOnly = true)
    public ReviewResponse getReview(UUID id) {
        return mapper.toResponse(review(id));
    }

    @Transactional
    public void updateReview(UUID owner, UpdateReviewRequest request) {
        ReviewEntity review = review(request.id());
        if (!owner.equals(review.getUserUuid())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the review author can edit it");
        }
        mapper.update(request, review);
    }

    private ReviewEntity review(UUID id) {
        return reviews.findByUuid(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }
}
