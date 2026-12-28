package org.magasbook.product.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.product.dto.request.CreateCategoryRequest;
import org.magasbook.product.dto.request.CreateProductRequest;
import org.magasbook.product.dto.request.UpdateProductRequest;
import org.magasbook.product.dto.response.CategoryResponse;
import org.magasbook.product.dto.response.ProductResponse;
import org.magasbook.product.mapper.ProductMapper;
import org.magasbook.product.model.CategoryEntity;
import org.magasbook.product.model.ProductEntity;
import org.magasbook.product.model.StatusProduct;
import org.magasbook.product.service.persistence.ProductPersistenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductPersistenceService productPersistenceService;
    private final ProductMapper productMapper;

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        productPersistenceService.requireUniqueTitle(request.title());
        ProductEntity product = productMapper.toEntity(request);
        product.setCategory(productPersistenceService.getCategory(request.categoryId()));
        return productMapper.toResponse(productPersistenceService.saveProduct(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID productId) {
        return productMapper.toResponse(productPersistenceService.getProduct(productId));
    }

    @Transactional
    public void updateProduct(UpdateProductRequest request) {
        ProductEntity product = productPersistenceService.getProductForUpdate(request.id());
        productPersistenceService.requireUniqueTitle(request.title(), product.getId());

        productMapper.update(request, product);
        product.setCategory(productPersistenceService.getCategory(request.categoryId()));
        productPersistenceService.saveProduct(product);
    }

    @Transactional
    public void changeStatus(UUID productId, StatusProduct status) {
        productPersistenceService.getProduct(productId).setStatus(status);
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        var category = new CategoryEntity();
        category.setTitle(request.title());
        if (request.parentId() != null) {
            category.setParent(productPersistenceService.getCategory(request.parentId()));
        }
        return productMapper.toResponse(productPersistenceService.saveCategory(category));
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategory(UUID categoryId) {
        return productMapper.toResponse(productPersistenceService.getCategory(categoryId));
    }
}
