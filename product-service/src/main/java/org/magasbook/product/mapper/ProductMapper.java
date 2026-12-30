package org.magasbook.product.mapper;

import org.magasbook.product.dto.request.CreateProductRequest;
import org.magasbook.product.dto.request.UpdateProductRequest;
import org.magasbook.product.dto.response.CategoryResponse;
import org.magasbook.product.dto.response.ProductResponse;
import org.magasbook.product.model.CategoryEntity;
import org.magasbook.product.model.ProductEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductMapper {
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    ProductEntity toEntity(CreateProductRequest request);

    @Mapping(target = "category", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "quantity", ignore = true)
    void update(UpdateProductRequest request, @MappingTarget ProductEntity product);

    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "categoryId", source = "category.uuid")
    ProductResponse toResponse(ProductEntity product);

    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "parentId", source = "parent.uuid")
    CategoryResponse toResponse(CategoryEntity category);
}
