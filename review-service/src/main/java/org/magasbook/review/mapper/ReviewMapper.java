package org.magasbook.review.mapper;

import org.magasbook.review.dto.request.CreateReviewRequest;
import org.magasbook.review.dto.request.UpdateReviewRequest;
import org.magasbook.review.dto.response.ReviewResponse;
import org.magasbook.review.model.ReviewEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReviewMapper {
    @Mapping(target = "userUuid", source = "ownerId")
    @Mapping(target = "productUuid", source = "request.productId")
    ReviewEntity toEntity(CreateReviewRequest request, java.util.UUID ownerId);

    @Mapping(target = "userUuid", ignore = true)
    @Mapping(target = "productUuid", ignore = true)
    void update(UpdateReviewRequest request, @MappingTarget ReviewEntity review);

    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "ownerId", source = "userUuid")
    @Mapping(target = "productId", source = "productUuid")
    ReviewResponse toResponse(ReviewEntity review);
}
