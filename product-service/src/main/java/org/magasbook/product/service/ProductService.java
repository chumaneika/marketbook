package org.magasbook.product.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.magasbook.product.dto.request.CreateCategoryRequest;
import org.magasbook.product.dto.request.CreateProductRequest;
import org.magasbook.product.dto.request.UpdateProductRequest;
import org.magasbook.product.dto.response.CategoryResponse;
import org.magasbook.product.dto.response.ProductResponse;
import org.magasbook.product.mapper.ProductMapper;
import org.magasbook.product.model.CategoryEntity;
import org.magasbook.product.model.ProductEntity;
import org.magasbook.product.model.StatusProduct;
import org.magasbook.product.repository.CategoryRepository;
import org.magasbook.product.repository.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ProductMapper mapper;

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        if (products.existsByTitle(request.title())) {
            throw duplicateTitle();
        }
        ProductEntity product = mapper.toEntity(request);
        product.setCategory(category(request.categoryId()));
        return mapper.toResponse(save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID id) {
        return mapper.toResponse(product(id));
    }

    @Transactional
    public void updateProduct(UpdateProductRequest request) {
        ProductEntity product = product(request.id());
        if (products.existsByTitleAndIdNot(request.title(), product.getId())) {
            throw duplicateTitle();
        }
        mapper.update(request, product);
        product.setCategory(category(request.categoryId()));
        save(product);
    }

    @Transactional
    public void changeStatus(UUID id, StatusProduct status) {
        product(id).setStatus(status);
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        var category = new CategoryEntity();
        category.setTitle(request.title());
        if (request.parentId() != null) {
            category.setParent(category(request.parentId()));
        }
        return mapper.toResponse(categories.save(category));
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategory(UUID id) {
        return mapper.toResponse(category(id));
    }

    private ProductEntity product(UUID id) {
        return products.findByUuid(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private CategoryEntity category(UUID id) {
        return categories.findByUuid(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
    }

    private ProductEntity save(ProductEntity product) {
        try {
            return products.saveAndFlush(product);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "products_title_key".equals(violation.getConstraintName())) {
                throw duplicateTitle();
            }
            throw exception;
        }
    }

    private static ResponseStatusException duplicateTitle() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "A product with this title already exists");
    }
}
