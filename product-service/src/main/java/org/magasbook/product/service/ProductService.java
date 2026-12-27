package org.magasbook.product.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.magasbook.product.dto.kafka.ProductBackInStockEvent;
import org.magasbook.product.dto.kafka.ProductOutOfStockEvent;
import org.magasbook.product.dto.request.CreateCategoryRequest;
import org.magasbook.product.dto.request.CreateProductRequest;
import org.magasbook.product.dto.request.UpdateProductRequest;
import org.magasbook.product.dto.response.CategoryResponse;
import org.magasbook.product.dto.response.ProductResponse;
import org.magasbook.product.exception.InvalidRequestException;
import org.magasbook.product.exception.ResourceNotFoundException;
import org.magasbook.product.kafka.publisher.ProductOutOfStockPublisher;
import org.magasbook.product.mapper.ProductMapper;
import org.magasbook.product.model.CategoryEntity;
import org.magasbook.product.model.ProductEntity;
import org.magasbook.product.model.StatusProduct;
import org.magasbook.product.repository.CategoryRepository;
import org.magasbook.product.repository.ProductRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;
    private final ProductOutOfStockPublisher productOutOfStockPublisher;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        if (productRepository.existsByTitle(request.title())) {
            throw duplicateTitle();
        }
        ProductEntity product = productMapper.toEntity(request);
        product.setCategory(category(request.categoryId()));
        return productMapper.toResponse(save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID productId) {
        return productMapper.toResponse(product(productId));
    }

    @Transactional
    public void updateProduct(UpdateProductRequest request) {
        UUID productId = request.id();
        ProductEntity product = productRepository.findForUpdateByUuid(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (productRepository.existsByTitleAndIdNot(request.title(), product.getId())) {
            throw duplicateTitle();
        }

        int previousQuantity = product.getQuantity();
        productMapper.update(request, product);
        product.setCategory(category(request.categoryId()));
        save(product);
        int currentQuantity = product.getQuantity();
        if (previousQuantity <= 0 && currentQuantity > 0) {
            applicationEventPublisher.publishEvent(new ProductBackInStockEvent(productId, currentQuantity));
        }
    }

    @Transactional
    public void changeStatus(UUID productId, StatusProduct status) {
        product(productId).setStatus(status);
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        var category = new CategoryEntity();
        category.setTitle(request.title());
        if (request.parentId() != null) {
            category.setParent(category(request.parentId()));
        }
        return productMapper.toResponse(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategory(UUID categoryId) {
        return productMapper.toResponse(category(categoryId));
    }

    private ProductEntity product(UUID productId) {
        return productRepository.findByUuid(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private CategoryEntity category(UUID categoryId) {
        return categoryRepository.findByUuid(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private ProductEntity save(ProductEntity product) {
        try {
            return productRepository.saveAndFlush(product);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "products_title_key".equals(violation.getConstraintName())) {
                throw duplicateTitle();
            }
            throw exception;
        }
    }

    private static InvalidRequestException duplicateTitle() {
        return new InvalidRequestException("A product with this title already exists");
    }

    public void checkStock() {
        var outOfStockProducts = productRepository.findByQuantityLessThanEqual(0);

        for (ProductEntity product : outOfStockProducts) {
            productOutOfStockPublisher.publish(new ProductOutOfStockEvent(product.getUuid()));
        }
    }

}
