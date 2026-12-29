package org.magasbook.review.controller;

import java.security.Principal;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.magasbook.review.dto.request.CreateReviewRequest;
import org.magasbook.review.dto.request.ReportReviewRequest;
import org.magasbook.review.dto.request.UpdateReviewRequest;
import org.magasbook.review.dto.response.ProductRatingResponse;
import org.magasbook.review.dto.response.ReviewResponse;
import org.magasbook.review.service.PurchaseService;
import org.magasbook.review.service.ReviewService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/review")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;
    private final PurchaseService purchaseService;

    @GetMapping("/me")
    public PagedModel<ReviewResponse> getMyReviews(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(reviewService.getMyReviews(UUID.fromString(principal.getName()),
                PageRequest.of(page, size)));
    }

    @GetMapping("/products/{productId}")
    public PagedModel<ReviewResponse> getProductReviews(@PathVariable UUID productId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(reviewService.getProductReviews(productId, PageRequest.of(page, size)));
    }

    @GetMapping("/products/{productId}/rating")
    public ProductRatingResponse getProductRating(@PathVariable UUID productId) {
        return reviewService.getProductRating(productId);
    }

    @GetMapping("/products/{productId}/purchased")
    public boolean hasPurchasedProduct(Principal principal, @PathVariable UUID productId) {
        return purchaseService.hasPurchasedProduct(UUID.fromString(principal.getName()), productId);
    }

    @PostMapping("/create")
    public ReviewResponse createReview(BearerTokenAuthentication caller, @Valid @RequestBody CreateReviewRequest request) {
        return reviewService.createReview(UUID.fromString(caller.getName()), caller.getToken().getTokenValue(), request);
    }

    @GetMapping("/{id}")
    public ReviewResponse getReview(@PathVariable("id") UUID reviewId) {
        return reviewService.getReview(reviewId);
    }

    @PutMapping("/update-review")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateReview(Principal principal, @Valid @RequestBody UpdateReviewRequest request) {
        reviewService.updateReview(UUID.fromString(principal.getName()), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(Principal principal, @PathVariable("id") UUID reviewId) {
        reviewService.deleteReview(UUID.fromString(principal.getName()), reviewId);
    }

    @PutMapping("/{id}/report")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reportReview(Principal principal, @PathVariable("id") UUID reviewId,
            @Valid @RequestBody ReportReviewRequest request) {
        reviewService.reportReview(UUID.fromString(principal.getName()), reviewId, request);
    }
}
