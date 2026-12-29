package org.magasbook.review.repository;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.review.dto.response.ProductRatingResponse;
import org.magasbook.review.model.ReviewEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {
    Optional<ReviewEntity> findByUuid(UUID uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ReviewEntity> findForUpdateByUuid(UUID reviewId);

    Page<ReviewEntity> findByProductUuidOrderByIdDesc(UUID productId, Pageable pageable);

    Page<ReviewEntity> findByUserUuidOrderByIdDesc(UUID userId, Pageable pageable);

    @Query("""
            select new org.magasbook.review.dto.response.ProductRatingResponse(avg(r.rating), count(r))
            from ReviewEntity r where r.productUuid = :productId
            """)
    ProductRatingResponse getProductRating(UUID productId);

    @Modifying
    @Query(value = """
            INSERT INTO review_reports (review_id, reporter_uuid, reason)
            VALUES (:reviewId, :reporterId, :reason)
            ON CONFLICT (review_id, reporter_uuid)
            DO UPDATE SET reason = EXCLUDED.reason, reported_at = now()
            """, nativeQuery = true)
    void saveReport(Long reviewId, UUID reporterId, String reason);
}
