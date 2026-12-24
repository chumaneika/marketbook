package org.magasbook.review.controller;

import java.security.Principal;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.magasbook.review.dto.request.CreateReviewRequest;
import org.magasbook.review.dto.request.UpdateReviewRequest;
import org.magasbook.review.dto.response.ReviewResponse;
import org.magasbook.review.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/review")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;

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
}
