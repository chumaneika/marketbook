package org.magasbook.product.service;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.product.dto.request.CreateCategoryRequest;
import org.magasbook.product.dto.request.CreateProductRequest;
import org.magasbook.product.dto.request.ProductFilterRequest;
import org.magasbook.product.dto.request.UpdateProductRequest;
import org.magasbook.product.dto.response.CategoryResponse;
import org.magasbook.product.dto.response.ProductResponse;
import org.magasbook.product.exception.InvalidRequestException;
import org.magasbook.product.mapper.ProductMapper;
import org.magasbook.product.model.CategoryEntity;
import org.magasbook.product.model.ProductEntity;
import org.magasbook.product.model.StatusProduct;
import org.magasbook.product.service.persistence.ProductPersistenceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductPersistenceService productPersistenceService;
    private final ProductMapper productMapper;

    @Transactional(readOnly = true)
    public Page<ProductResponse> getProducts(ProductFilterRequest filter, Pageable pageable) {
        Integer minPrice = filter.minPrice();
        Integer maxPrice = filter.maxPrice();
        if ((minPrice != null && minPrice < 0) || (maxPrice != null && maxPrice < 0)
                || (minPrice != null && maxPrice != null && minPrice > maxPrice)) {
            throw new InvalidRequestException("Invalid price range");
        }
        return productPersistenceService.getProducts(filter, pageable).map(productMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getNewProducts(Pageable pageable) {
        return productPersistenceService.getNewProducts(pageable).map(productMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getPopularProducts(Pageable pageable) {
        return productPersistenceService.getPopularProducts(pageable).map(productMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getSimilarProducts(UUID productId, Pageable pageable) {
        ProductEntity product = productPersistenceService.getProduct(productId);
        return productPersistenceService.getSimilarProducts(product, pageable).map(productMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories() {
        return productPersistenceService.getCategories().stream().map(productMapper::toResponse).toList();
    }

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

        if (request.quantity() != null && !request.quantity().equals(product.getQuantity())) {
            if (!product.getQuantity().equals(request.expectedQuantity())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock quantity changed");
            }
            product.setQuantity(request.quantity());
        }
        productMapper.update(request, product);
        product.setCategory(productPersistenceService.getCategory(request.categoryId()));
        productPersistenceService.saveProduct(product);
    }

    @Transactional
    public void changeStatus(UUID productId, StatusProduct status) {
        productPersistenceService.getProductForUpdate(productId).setStatus(status);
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
