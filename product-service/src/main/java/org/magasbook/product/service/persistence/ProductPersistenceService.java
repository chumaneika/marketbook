package org.magasbook.product.service.persistence;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.magasbook.product.exception.InvalidRequestException;
import org.magasbook.product.exception.ResourceNotFoundException;
import org.magasbook.product.model.CategoryEntity;
import org.magasbook.product.model.ProductEntity;
import org.magasbook.product.repository.CategoryRepository;
import org.magasbook.product.repository.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ProductPersistenceService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public void requireUniqueTitle(String title) {
        if (productRepository.existsByTitle(title)) {
            throw duplicateTitle();
        }
    }

    public void requireUniqueTitle(String title, Long productId) {
        if (productRepository.existsByTitleAndIdNot(title, productId)) {
            throw duplicateTitle();
        }
    }

    public ProductEntity getProductForUpdate(UUID productId) {
        return productRepository.findForUpdateByUuid(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    public CategoryEntity saveCategory(CategoryEntity category) {
        return categoryRepository.save(category);
    }

    public ProductEntity getProduct(UUID productId) {
        return productRepository.findByUuid(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    public CategoryEntity getCategory(UUID categoryId) {
        return categoryRepository.findByUuid(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    public ProductEntity saveProduct(ProductEntity product) {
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
}
